package com.example.devkit.engine

import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class JwtVerificationState(val label: String) {
    UNVERIFIED("Decoded · Unverified"),
    VALID_SIGNATURE("Valid Signature"),
    INVALID_SIGNATURE("Invalid Signature"),
    EXPIRED("Expired Token"),
    UNSUPPORTED_ALG("Unsupported / Insecure Alg"),
    MALFORMED("Malformed JWT")
}

data class JwtClaimSummary(
    val key: String,
    val label: String,
    val value: String,
    val detail: String = ""
)

data class JwtInspectionResult(
    val state: JwtVerificationState,
    val algorithm: String,
    val headerPretty: String,
    val payloadPretty: String,
    val claims: List<JwtClaimSummary>,
    val validityMessage: String,
    val errorMessage: String? = null
)

object JwtEngine {

    private val supportedHmac = mapOf(
        "HS256" to "HmacSHA256",
        "HS384" to "HmacSHA384",
        "HS512" to "HmacSHA512"
    )

    fun inspect(token: String, secretForVerification: String = "", nowEpochSec: Long = System.currentTimeMillis() / 1000L): JwtInspectionResult {
        val trimmed = token.trim().removePrefix("Bearer ").trim()
        val parts = trimmed.split(".")
        if (parts.size != 3) {
            return JwtInspectionResult(
                state = JwtVerificationState.MALFORMED,
                algorithm = "Unknown",
                headerPretty = "",
                payloadPretty = "",
                claims = emptyList(),
                validityMessage = "JWT must have 3 dot-separated segments (header.payload.signature).",
                errorMessage = "Invalid segment count: ${parts.size}"
            )
        }

        return runCatching {
            val headerJson = JSONObject(decodeBase64Url(parts[0]))
            val payloadJson = JSONObject(decodeBase64Url(parts[1]))
            val alg = headerJson.optString("alg", "none")

            val claims = extractClaims(payloadJson, nowEpochSec)
            val exp = if (payloadJson.has("exp")) payloadJson.optLong("exp", -1L) else -1L
            val nbf = if (payloadJson.has("nbf")) payloadJson.optLong("nbf", -1L) else -1L

            val isExpired = exp > 0 && nowEpochSec >= exp
            val notYetValid = nbf > 0 && nowEpochSec < nbf
            val validityMsg = when {
                isExpired -> "Expired ${formatDuration(nowEpochSec - exp)} ago"
                notYetValid -> "Not valid for another ${formatDuration(nbf - nowEpochSec)}"
                exp > 0 -> "Valid for ${formatDuration(exp - nowEpochSec)}"
                else -> "No exp claim present"
            }

            // Explicitly reject insecure 'none' algorithm
            if (alg.equals("none", ignoreCase = true) || alg.isBlank()) {
                return JwtInspectionResult(
                    state = JwtVerificationState.UNSUPPORTED_ALG,
                    algorithm = alg.ifBlank { "missing" },
                    headerPretty = headerJson.toString(2),
                    payloadPretty = payloadJson.toString(2),
                    claims = claims,
                    validityMessage = "Rejected: unsigned 'none' algorithm is insecure.",
                    errorMessage = "Algorithm 'none' is explicitly rejected."
                )
            }

            val state = when {
                secretForVerification.isBlank() -> if (isExpired) JwtVerificationState.EXPIRED else JwtVerificationState.UNVERIFIED
                alg !in supportedHmac -> JwtVerificationState.UNSUPPORTED_ALG
                else -> {
                    val expectedSig = computeHmac(
                        jcaAlg = supportedHmac.getValue(alg),
                        signingInput = "${parts[0]}.${parts[1]}",
                        secret = secretForVerification
                    )
                    val providedSig = runCatching { decodeBase64UrlBytes(parts[2]) }.getOrNull()
                    val sigOk = providedSig != null && MessageDigest.isEqual(expectedSig, providedSig)
                    when {
                        !sigOk -> JwtVerificationState.INVALID_SIGNATURE
                        isExpired -> JwtVerificationState.EXPIRED
                        else -> JwtVerificationState.VALID_SIGNATURE
                    }
                }
            }

            JwtInspectionResult(
                state = state,
                algorithm = alg,
                headerPretty = headerJson.toString(2),
                payloadPretty = payloadJson.toString(2),
                claims = claims,
                validityMessage = validityMsg
            )
        }.getOrElse { err ->
            JwtInspectionResult(
                state = JwtVerificationState.MALFORMED,
                algorithm = "Unknown",
                headerPretty = "",
                payloadPretty = "",
                claims = emptyList(),
                validityMessage = "Failed to decode JWT",
                errorMessage = err.message ?: "Malformed Base64URL or JSON"
            )
        }
    }

    fun generateTestToken(
        payloadJsonRaw: String,
        secret: String,
        algorithm: String = "HS256"
    ): Result<String> = runCatching {
        val jcaAlg = supportedHmac[algorithm]
            ?: throw IllegalArgumentException("Supported signing algorithms: HS256, HS384, HS512")
        require(secret.isNotEmpty()) { "Signing secret cannot be empty." }
        val payloadObj = JSONObject(payloadJsonRaw)
        val headerObj = JSONObject().apply {
            put("alg", algorithm)
            put("typ", "JWT")
        }
        val encHeader = encodeBase64Url(headerObj.toString().toByteArray(Charsets.UTF_8))
        val encPayload = encodeBase64Url(payloadObj.toString().toByteArray(Charsets.UTF_8))
        val signingInput = "$encHeader.$encPayload"
        val sig = computeHmac(jcaAlg, signingInput, secret)
        "$signingInput.${encodeBase64Url(sig)}"
    }

    private fun computeHmac(jcaAlg: String, signingInput: String, secret: String): ByteArray {
        val mac = Mac.getInstance(jcaAlg)
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), jcaAlg))
        return mac.doFinal(signingInput.toByteArray(Charsets.UTF_8))
    }

    private fun extractClaims(payload: JSONObject, nowSec: Long): List<JwtClaimSummary> {
        val list = mutableListOf<JwtClaimSummary>()
        val std = listOf(
            "iss" to "Issuer",
            "sub" to "Subject",
            "aud" to "Audience",
            "jti" to "JWT ID"
        )
        std.forEach { (k, label) ->
            if (payload.has(k)) {
                list.add(JwtClaimSummary(k, label, payload.get(k).toString()))
            }
        }
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        listOf("iat" to "Issued At", "nbf" to "Not Before", "exp" to "Expires At").forEach { (k, label) ->
            if (payload.has(k)) {
                val ts = payload.optLong(k, -1L)
                if (ts > 0) {
                    val iso = isoFmt.format(Date(ts * 1000L))
                    val rel = if (k == "exp") {
                        if (ts > nowSec) "in ${formatDuration(ts - nowSec)}" else "${formatDuration(nowSec - ts)} ago"
                    } else ""
                    list.add(JwtClaimSummary(k, label, ts.toString(), "$iso ${if (rel.isNotEmpty()) "($rel)" else ""}".trim()))
                }
            }
        }
        return list
    }

    private fun formatDuration(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        val days = s / 86400
        val hours = (s % 86400) / 3600
        val mins = (s % 3600) / 60
        val secs = s % 60
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${mins}m"
            mins > 0 -> "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    }

    private fun decodeBase64UrlBytes(input: String): ByteArray = Base64Codec.decode(input)

    private fun decodeBase64Url(input: String): String =
        String(decodeBase64UrlBytes(input), Charsets.UTF_8)

    private fun encodeBase64Url(bytes: ByteArray): String =
        Base64Codec.encode(bytes, urlSafe = true, pad = false)
}
