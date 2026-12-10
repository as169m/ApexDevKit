package com.example.devkit.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class DnsLookupResult(
    val host: String,
    val addresses: List<String>,
    val canonicalHost: String,
    val elapsedMs: Long,
    val error: String? = null
)

data class TcpProbeResult(
    val host: String,
    val port: Int,
    val reachable: Boolean,
    val connectLatencyMs: Long,
    val note: String
)

data class TlsCertificateReport(
    val host: String,
    val port: Int,
    val protocol: String,
    val cipherSuite: String,
    val subject: String,
    val issuer: String,
    val validFrom: String,
    val validUntil: String,
    val daysRemaining: Long,
    val sha256Fingerprint: String,
    val subjectAltNames: List<String>,
    val chainLength: Int,
    val error: String? = null
)

data class SubnetInfo(
    val cidr: String,
    val networkAddress: String,
    val broadcastAddress: String,
    val subnetMask: String,
    val firstUsableHost: String,
    val lastUsableHost: String,
    val usableHostCount: Long,
    val error: String? = null
)

object NetworkDiagnosticsEngine {

    suspend fun dnsLookup(host: String): DnsLookupResult = withContext(Dispatchers.IO) {
        val clean = sanitizeHost(host)
        val start = System.nanoTime()
        runCatching {
            val all = InetAddress.getAllByName(clean)
            val elapsed = (System.nanoTime() - start) / 1_000_000L
            DnsLookupResult(
                host = clean,
                addresses = all.mapNotNull { it.hostAddress }.distinct(),
                canonicalHost = all.firstOrNull()?.canonicalHostName ?: clean,
                elapsedMs = elapsed
            )
        }.getOrElse {
            DnsLookupResult(clean, emptyList(), "", (System.nanoTime() - start) / 1_000_000L, it.message ?: "DNS resolution failed")
        }
    }

    /**
     * Measures TCP 3-way handshake connection time (explicitly NOT ICMP ping).
     */
    suspend fun tcpConnectProbe(host: String, port: Int = 443, timeoutMs: Int = 4000): TcpProbeResult = withContext(Dispatchers.IO) {
        val clean = sanitizeHost(host)
        val safePort = port.coerceIn(1, 65535)
        val start = System.nanoTime()
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(clean, safePort), timeoutMs)
            }
            val elapsed = (System.nanoTime() - start) / 1_000_000L
            TcpProbeResult(clean, safePort, true, elapsed, "TCP handshake succeeded (not ICMP ping)")
        }.getOrElse {
            val elapsed = (System.nanoTime() - start) / 1_000_000L
            TcpProbeResult(clean, safePort, false, elapsed, it.message ?: "TCP connection failed")
        }
    }

    suspend fun inspectTlsCertificate(host: String, port: Int = 443, timeoutMs: Int = 6000): TlsCertificateReport = withContext(Dispatchers.IO) {
        val clean = sanitizeHost(host)
        val safePort = port.coerceIn(1, 65535)
        runCatching {
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val socket = factory.createSocket() as SSLSocket
            socket.use { ssl ->
                val params = ssl.sslParameters
                params.serverNames = listOf(SNIHostName(clean))
                params.endpointIdentificationAlgorithm = "HTTPS"
                ssl.sslParameters = params
                ssl.connect(InetSocketAddress(clean, safePort), timeoutMs)
                ssl.soTimeout = timeoutMs
                ssl.startHandshake()

                val session = ssl.session
                val certs = session.peerCertificates.filterIsInstance<X509Certificate>()
                val leaf = certs.firstOrNull() ?: throw IllegalStateException("No X509 peer certificate returned")
                val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val daysLeft = (leaf.notAfter.time - System.currentTimeMillis()) / (1000L * 60L * 60L * 24L)
                val sha256 = MessageDigest.getInstance("SHA-256")
                    .digest(leaf.encoded)
                    .joinToString(":") { "%02X".format(it) }
                val sans = runCatching {
                    leaf.subjectAlternativeNames?.mapNotNull { entry -> entry.getOrNull(1)?.toString() }.orEmpty()
                }.getOrDefault(emptyList())

                TlsCertificateReport(
                    host = clean,
                    port = safePort,
                    protocol = session.protocol,
                    cipherSuite = session.cipherSuite,
                    subject = leaf.subjectX500Principal.name,
                    issuer = leaf.issuerX500Principal.name,
                    validFrom = fmt.format(leaf.notBefore),
                    validUntil = fmt.format(leaf.notAfter),
                    daysRemaining = daysLeft,
                    sha256Fingerprint = sha256,
                    subjectAltNames = sans.take(12),
                    chainLength = certs.size
                )
            }
        }.getOrElse {
            TlsCertificateReport(
                host = clean, port = safePort, protocol = "", cipherSuite = "",
                subject = "", issuer = "", validFrom = "", validUntil = "",
                daysRemaining = 0, sha256Fingerprint = "", subjectAltNames = emptyList(),
                chainLength = 0, error = it.message ?: "TLS inspection failed"
            )
        }
    }

    fun calculateIpv4Subnet(cidrInput: String): SubnetInfo {
        return runCatching {
            val parts = cidrInput.trim().split("/")
            require(parts.size == 2) { "Expected IPv4 CIDR format like 192.168.1.0/24" }
            val octets = parts[0].split(".").map { it.toInt() }
            require(octets.size == 4 && octets.all { it in 0..255 }) { "Invalid IPv4 address" }
            val prefix = parts[1].toInt()
            require(prefix in 0..32) { "Prefix length must be 0..32" }

            val ipLong = ((octets[0].toLong() shl 24) or (octets[1].toLong() shl 16) or (octets[2].toLong() shl 8) or octets[3].toLong()) and 0xFFFFFFFFL
            val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
            val network = ipLong and mask
            val broadcast = network or (mask.inv() and 0xFFFFFFFFL)
            val totalAddresses = 1L shl (32 - prefix)
            val usable = when {
                prefix == 32 -> 1L
                prefix == 31 -> 2L
                else -> (totalAddresses - 2L).coerceAtLeast(0L)
            }
            val firstHost = if (prefix >= 31) network else network + 1L
            val lastHost = if (prefix >= 31) broadcast else broadcast - 1L

            SubnetInfo(
                cidr = "${longToIpv4(network)}/$prefix",
                networkAddress = longToIpv4(network),
                broadcastAddress = longToIpv4(broadcast),
                subnetMask = longToIpv4(mask),
                firstUsableHost = longToIpv4(firstHost),
                lastUsableHost = longToIpv4(lastHost),
                usableHostCount = usable
            )
        }.getOrElse {
            SubnetInfo(cidrInput, "", "", "", "", "", 0L, it.message ?: "Invalid CIDR")
        }
    }

    private fun longToIpv4(ip: Long): String =
        "${(ip ushr 24) and 255}.${(ip ushr 16) and 255}.${(ip ushr 8) and 255}.${ip and 255}"

    private fun sanitizeHost(raw: String): String =
        raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore(":")
}
