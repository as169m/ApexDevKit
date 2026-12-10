package com.example.devkit.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CommandRiskLevel(val label: String) {
    READ_ONLY("Read-Only"),
    MODIFYING("Modifying"),
    PRIVILEGED("Privileged"),
    DESTRUCTIVE("Destructive")
}

data class ServerCommandTemplate(
    val id: String,
    val category: String,
    val title: String,
    val command: String,
    val description: String,
    val risk: CommandRiskLevel
)

data class ConsoleOutputLine(
    val text: String,
    val isError: Boolean = false,
    val isPrompt: Boolean = false
)

/**
 * Mode A Native DevKit Command Console + Categorized Server Command Library.
 * Executes only registered offline/diagnostic DevKit handlers — never passes user strings to Android shell.
 */
object ConsoleCommandEngine {

    val serverCommandLibrary: List<ServerCommandTemplate> = listOf(
        ServerCommandTemplate("disk_usage", "Disk & System", "Disk Free Summary", "df -hT --exclude-type=tmpfs", "Inspect mounted filesystems and free space.", CommandRiskLevel.READ_ONLY),
        ServerCommandTemplate("mem_free", "Disk & System", "Memory & Swap Usage", "free -m", "Show physical RAM, buffers, and swap in MiB.", CommandRiskLevel.READ_ONLY),
        ServerCommandTemplate("uptime_load", "Disk & System", "System Uptime & Load", "uptime && lscpu | head -n 12", "Check load averages and CPU topology.", CommandRiskLevel.READ_ONLY),
        ServerCommandTemplate("nginx_test", "Nginx", "Validate Nginx Config", "sudo nginx -t", "Syntax-check Nginx virtual hosts before reload.", CommandRiskLevel.PRIVILEGED),
        ServerCommandTemplate("nginx_reload", "Nginx", "Graceful Nginx Reload", "sudo systemctl reload nginx", "Reload Nginx configuration without dropping connections.", CommandRiskLevel.PRIVILEGED),
        ServerCommandTemplate("journal_nginx", "Logs", "Today's Nginx Journal", "journalctl -u nginx --since today -n 80 --no-pager", "Inspect recent Nginx systemd log entries.", CommandRiskLevel.READ_ONLY),
        ServerCommandTemplate("docker_ps", "Docker", "Running Containers", "docker ps --format \"table {{.Names}}\\t{{.Status}}\\t{{.Ports}}\"", "List active Docker containers and port bindings.", CommandRiskLevel.READ_ONLY),
        ServerCommandTemplate("docker_prune", "Docker", "Prune Unused Images", "docker image prune -a --filter \"until=168h\"", "Remove unused container images older than 7 days.", CommandRiskLevel.DESTRUCTIVE),
        ServerCommandTemplate("git_status", "Git", "Compact Git Status", "git status -sb && git log -n 5 --oneline", "Show branch status and last 5 commits.", CommandRiskLevel.READ_ONLY),
        ServerCommandTemplate("mysql_proc", "MySQL", "Active MySQL Queries", "mysql -e \"SHOW FULL PROCESSLIST;\"", "Inspect currently running MySQL connections.", CommandRiskLevel.READ_ONLY),
        ServerCommandTemplate("ports_listen", "Networking", "Listening TCP Sockets", "ss -tulnp", "Show active listening network sockets.", CommandRiskLevel.READ_ONLY),
        ServerCommandTemplate("systemd_fail", "Systemd", "Failed Units Check", "systemctl --failed", "Identify any failed Linux systemd units.", CommandRiskLevel.READ_ONLY)
    )

    suspend fun executeCommand(rawInput: String): List<ConsoleOutputLine> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return emptyList()
        val parts = trimmed.split(Regex("\\s+"), limit = 3)
        val cmd = parts[0].lowercase()
        val arg1 = parts.getOrElse(1) { "" }
        val arg2 = parts.getOrElse(2) { "" }
        val rest = trimmed.removePrefix(parts[0]).trim()

        return when (cmd) {
            "help", "?" -> listOf(
                ConsoleOutputLine("Apex DevKit Native Console (Mode A · Offline & Verified Net)"),
                ConsoleOutputLine("Registered commands:"),
                ConsoleOutputLine("  uuid                       Generate UUID v4 + ULID"),
                ConsoleOutputLine("  pass [len]                 Generate SecureRandom password"),
                ConsoleOutputLine("  hash <sha256|sha512|md5> <text>  Compute digest"),
                ConsoleOutputLine("  b64 enc|dec <text>         Base64 encode or decode"),
                ConsoleOutputLine("  hex enc|dec <text>         Hex encode or decode"),
                ConsoleOutputLine("  json <raw-json>            Validate & pretty-print JSON"),
                ConsoleOutputLine("  jwt <token>                Decode JWT header & claims"),
                ConsoleOutputLine("  cidr <ip/prefix>           IPv4 subnet calculation"),
                ConsoleOutputLine("  date [epoch|iso]           Convert timestamp (UTC + IST)"),
                ConsoleOutputLine("  dns <host>                 Resolve host DNS records"),
                ConsoleOutputLine("  tls <host>                 Inspect remote TLS cert"),
                ConsoleOutputLine("  clear                      Clear console buffer")
            )
            "uuid" -> listOf(
                ConsoleOutputLine("UUID v4 : ${CryptographyEngine.generateUuidV4()}"),
                ConsoleOutputLine("ULID    : ${CryptographyEngine.generateUlid()}")
            )
            "pass" -> {
                val len = arg1.toIntOrNull() ?: 20
                val res = CryptographyEngine.generatePassword(len)
                listOf(
                    ConsoleOutputLine("Password : ${res.password}"),
                    ConsoleOutputLine("Entropy  : %.1f bits".format(Locale.US, res.entropyBits))
                )
            }
            "hash" -> {
                if (arg1.isEmpty() || arg2.isEmpty()) {
                    listOf(ConsoleOutputLine("Usage: hash <sha256|sha384|sha512|md5> <text>", isError = true))
                } else {
                    val alg = when (arg1.lowercase()) {
                        "sha256", "sha-256" -> HashAlgorithm.SHA256
                        "sha384", "sha-384" -> HashAlgorithm.SHA384
                        "sha512", "sha-512" -> HashAlgorithm.SHA512
                        "sha1", "sha-1" -> HashAlgorithm.SHA1
                        "md5" -> HashAlgorithm.MD5
                        else -> null
                    }
                    if (alg == null) {
                        listOf(ConsoleOutputLine("Unsupported algorithm '$arg1'. Use sha256, sha384, sha512, sha1, or md5.", isError = true))
                    } else {
                        val digest = CryptographyEngine.hash(arg2, alg)
                        val note = if (alg.isLegacy) " [Legacy checksum only]" else ""
                        listOf(ConsoleOutputLine("${alg.jcaName}$note: $digest"))
                    }
                }
            }
            "b64", "base64" -> {
                if (arg1.lowercase() == "enc" && arg2.isNotEmpty()) {
                    listOf(ConsoleOutputLine(EncodingEngine.encode(arg2, EncodingFormat.BASE64).getOrThrow()))
                } else if (arg1.lowercase() == "dec" && arg2.isNotEmpty()) {
                    EncodingEngine.decode(arg2, EncodingFormat.BASE64).fold(
                        onSuccess = { listOf(ConsoleOutputLine(it)) },
                        onFailure = { listOf(ConsoleOutputLine("Decode error: ${it.message}", isError = true)) }
                    )
                } else {
                    listOf(ConsoleOutputLine("Usage: b64 enc <text> | b64 dec <base64>", isError = true))
                }
            }
            "hex" -> {
                if (arg1.lowercase() == "enc" && arg2.isNotEmpty()) {
                    listOf(ConsoleOutputLine(EncodingEngine.encode(arg2, EncodingFormat.HEX).getOrThrow()))
                } else if (arg1.lowercase() == "dec" && arg2.isNotEmpty()) {
                    EncodingEngine.decode(arg2, EncodingFormat.HEX).fold(
                        onSuccess = { listOf(ConsoleOutputLine(it)) },
                        onFailure = { listOf(ConsoleOutputLine("Decode error: ${it.message}", isError = true)) }
                    )
                } else {
                    listOf(ConsoleOutputLine("Usage: hex enc <text> | hex dec <hex>", isError = true))
                }
            }
            "json" -> {
                when (val res = JsonProcessingEngine.format(rest)) {
                    is JsonEngineResult.Success -> res.output.lines().map { ConsoleOutputLine(it) }
                    is JsonEngineResult.Error -> listOf(ConsoleOutputLine("JSON Error: ${res.message}", isError = true))
                }
            }
            "jwt" -> {
                val res = JwtEngine.inspect(rest)
                if (res.errorMessage != null) {
                    listOf(ConsoleOutputLine("JWT Error: ${res.errorMessage}", isError = true))
                } else {
                    listOf(
                        ConsoleOutputLine("State : ${res.state.label} | Alg: ${res.algorithm}"),
                        ConsoleOutputLine("Valid : ${res.validityMessage}"),
                        ConsoleOutputLine("Payload:\n${res.payloadPretty}")
                    )
                }
            }
            "cidr" -> {
                val sub = NetworkDiagnosticsEngine.calculateIpv4Subnet(rest)
                if (sub.error != null) {
                    listOf(ConsoleOutputLine("CIDR Error: ${sub.error}", isError = true))
                } else {
                    listOf(
                        ConsoleOutputLine("Network   : ${sub.cidr} (Mask ${sub.subnetMask})"),
                        ConsoleOutputLine("Broadcast : ${sub.broadcastAddress}"),
                        ConsoleOutputLine("Usable    : ${sub.firstUsableHost} - ${sub.lastUsableHost} (${sub.usableHostCount} hosts)")
                    )
                }
            }
            "date" -> {
                val input = rest.ifEmpty { (System.currentTimeMillis() / 1000L).toString() }
                TimestampNumberEngine.convertEpoch(input).fold(
                    onSuccess = {
                        listOf(
                            ConsoleOutputLine("Epoch : ${it.epochSeconds}s (${it.epochMillis}ms)"),
                            ConsoleOutputLine("UTC   : ${it.isoUtc}"),
                            ConsoleOutputLine("IST   : ${it.istFormatted}")
                        )
                    },
                    onFailure = { listOf(ConsoleOutputLine("Date error: ${it.message}", isError = true)) }
                )
            }
            "dns" -> {
                if (rest.isEmpty()) listOf(ConsoleOutputLine("Usage: dns <hostname>", isError = true))
                else {
                    val res = NetworkDiagnosticsEngine.dnsLookup(rest)
                    if (res.error != null) listOf(ConsoleOutputLine("DNS error: ${res.error}", isError = true))
                    else listOf(
                        ConsoleOutputLine("Host ${res.host} (${res.elapsedMs}ms) → ${res.addresses.joinToString(", ")}")
                    )
                }
            }
            "tls" -> {
                if (rest.isEmpty()) listOf(ConsoleOutputLine("Usage: tls <hostname>", isError = true))
                else {
                    val rep = NetworkDiagnosticsEngine.inspectTlsCertificate(rest)
                    if (rep.error != null) listOf(ConsoleOutputLine("TLS error: ${rep.error}", isError = true))
                    else listOf(
                        ConsoleOutputLine("${rep.protocol} · ${rep.cipherSuite}"),
                        ConsoleOutputLine("Subject : ${rep.subject}"),
                        ConsoleOutputLine("Issuer  : ${rep.issuer}"),
                        ConsoleOutputLine("Expires : ${rep.validUntil} (${rep.daysRemaining}d remaining)")
                    )
                }
            }
            else -> listOf(
                ConsoleOutputLine("Unknown command '$cmd'. Type 'help' to see registered DevKit commands.", isError = true),
                ConsoleOutputLine("Note: Unrestricted Android shell execution is intentionally disabled for security.")
            )
        }
    }

    fun formatTimestampNow(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
}
