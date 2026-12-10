package com.example.devkit.engine

import com.example.devkit.core.sdk.ApexSecretRedactor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

enum class HttpMethod(val supportsBody: Boolean) {
    GET(false),
    POST(true),
    PUT(true),
    PATCH(true),
    DELETE(true),
    HEAD(false),
    OPTIONS(false)
}

enum class ApiAuthType(val label: String) {
    NONE("None"),
    BEARER("Bearer Token"),
    API_KEY("API Key Header"),
    BASIC("Basic Auth")
}

data class ApiRequestSpec(
    val method: HttpMethod,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val body: String = "",
    val contentType: String = "application/json",
    val authType: ApiAuthType = ApiAuthType.NONE,
    val authValue: String = "",
    val authKeyName: String = "X-API-Key",
    val timeoutSeconds: Long = 15L
)

data class ApiResponseResult(
    val statusCode: Int,
    val statusMessage: String,
    val elapsedMs: Long,
    val bodyBytes: Long,
    val truncated: Boolean,
    val headers: List<Pair<String, String>>,
    val body: String,
    val formattedBody: String,
    val tlsInfo: String,
    val finalUrl: String,
    val errorMessage: String? = null
)

/**
 * Real OkHttp REST API client.
 * Enforces standard TLS certificate verification and strict response size limits.
 */
object ApiRequestEngine {
    private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024 // 2 MB cap

    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun execute(spec: ApiRequestSpec): ApiResponseResult = withContext(Dispatchers.IO) {
        val cleanUrl = spec.url.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true) && !cleanUrl.startsWith("http://", ignoreCase = true)) {
            return@withContext ApiResponseResult(
                statusCode = 0,
                statusMessage = "Invalid URL",
                elapsedMs = 0,
                bodyBytes = 0,
                truncated = false,
                headers = emptyList(),
                body = "",
                formattedBody = "",
                tlsInfo = "",
                finalUrl = cleanUrl,
                errorMessage = "URL must start with https:// or http://"
            )
        }

        val startNs = System.nanoTime()
        runCatching {
            val client = baseClient.newBuilder()
                .connectTimeout(spec.timeoutSeconds.coerceIn(3, 60), TimeUnit.SECONDS)
                .readTimeout(spec.timeoutSeconds.coerceIn(3, 60), TimeUnit.SECONDS)
                .build()

            val reqBuilder = Request.Builder().url(cleanUrl)
            spec.headers.forEach { (k, v) ->
                if (k.isNotBlank()) reqBuilder.header(k.trim(), v.trim())
            }
            applyAuth(reqBuilder, spec)

            val requestBody = if (spec.method.supportsBody) {
                spec.body.toRequestBody(spec.contentType.toMediaTypeOrNull())
            } else null

            reqBuilder.method(spec.method.name, requestBody)

            client.newCall(reqBuilder.build()).execute().use { resp ->
                val elapsed = (System.nanoTime() - startNs) / 1_000_000L
                val rawSource = resp.body?.source()
                val rawBytes = if (rawSource != null) {
                    val peek = rawSource.peek()
                    val buf = okio.Buffer()
                    var total = 0L
                    var truncated = false
                    while (true) {
                        val read = peek.read(buf, 8192)
                        if (read == -1L) break
                        total += read
                        if (total >= MAX_RESPONSE_BYTES) {
                            truncated = true
                            break
                        }
                    }
                    buf.readByteArray() to truncated
                } else {
                    ByteArray(0) to false
                }

                val textBody = String(rawBytes.first, Charsets.UTF_8)
                val formatted = when (val jsonFmt = JsonProcessingEngine.format(textBody)) {
                    is JsonEngineResult.Success -> jsonFmt.output
                    is JsonEngineResult.Error -> textBody
                }
                val handshake = resp.handshake
                val tlsSummary = if (handshake != null) {
                    "${handshake.tlsVersion.javaName} · ${handshake.cipherSuite.javaName}"
                } else "Cleartext HTTP (no TLS)"

                ApiResponseResult(
                    statusCode = resp.code,
                    statusMessage = resp.message,
                    elapsedMs = elapsed,
                    bodyBytes = rawBytes.first.size.toLong(),
                    truncated = rawBytes.second,
                    headers = resp.headers.map { it.first to it.second },
                    body = textBody,
                    formattedBody = formatted,
                    tlsInfo = tlsSummary,
                    finalUrl = resp.request.url.toString()
                )
            }
        }.getOrElse { err ->
            val elapsed = (System.nanoTime() - startNs) / 1_000_000L
            ApiResponseResult(
                statusCode = 0,
                statusMessage = "Request Failed",
                elapsedMs = elapsed,
                bodyBytes = 0,
                truncated = false,
                headers = emptyList(),
                body = "",
                formattedBody = "",
                tlsInfo = "",
                finalUrl = cleanUrl,
                errorMessage = ApexSecretRedactor.redact(err.message ?: err.javaClass.simpleName)
            )
        }
    }

    private fun applyAuth(builder: Request.Builder, spec: ApiRequestSpec) {
        if (spec.authValue.isBlank()) return
        when (spec.authType) {
            ApiAuthType.NONE -> Unit
            ApiAuthType.BEARER -> builder.header("Authorization", "Bearer ${spec.authValue.trim()}")
            ApiAuthType.API_KEY -> builder.header(spec.authKeyName.ifBlank { "X-API-Key" }, spec.authValue.trim())
            ApiAuthType.BASIC -> {
                val encoded = Base64Codec.encode(spec.authValue.toByteArray(Charsets.UTF_8), urlSafe = false, pad = true)
                builder.header("Authorization", "Basic $encoded")
            }
        }
    }

    fun generateCodeSnippet(spec: ApiRequestSpec, target: String, redactSecrets: Boolean = true): String {
        val effectiveHeaders = linkedMapOf<String, String>().apply {
            putAll(spec.headers)
            if (spec.authType != ApiAuthType.NONE && spec.authValue.isNotBlank()) {
                val safeVal = if (redactSecrets) "{{SECRET_TOKEN}}" else spec.authValue
                when (spec.authType) {
                    ApiAuthType.BEARER -> put("Authorization", "Bearer $safeVal")
                    ApiAuthType.API_KEY -> put(spec.authKeyName.ifBlank { "X-API-Key" }, safeVal)
                    ApiAuthType.BASIC -> put("Authorization", "Basic $safeVal")
                    ApiAuthType.NONE -> Unit
                }
            }
        }

        return when (target) {
            "cURL" -> buildString {
                append("curl -X ${spec.method.name} \"${spec.url}\"")
                effectiveHeaders.forEach { (k, v) -> append(" \\\n  -H \"$k: $v\"") }
                if (spec.method.supportsBody && spec.body.isNotBlank()) {
                    val escaped = spec.body.replace("'", "'\\''")
                    append(" \\\n  -H \"Content-Type: ${spec.contentType}\" \\\n  -d '$escaped'")
                }
            }
            "Kotlin OkHttp" -> buildString {
                appendLine("val client = OkHttpClient()")
                if (spec.method.supportsBody && spec.body.isNotBlank()) {
                    appendLine("val body = \"\"\"${spec.body}\"\"\".toRequestBody(\"${spec.contentType}\".toMediaType())")
                }
                appendLine("val request = Request.Builder()")
                appendLine("    .url(\"${spec.url}\")")
                effectiveHeaders.forEach { (k, v) -> appendLine("    .header(\"$k\", \"$v\")") }
                val bodyArg = if (spec.method.supportsBody && spec.body.isNotBlank()) "body" else "null"
                appendLine("    .method(\"${spec.method.name}\", $bodyArg)")
                appendLine("    .build()")
                append("val response = client.newCall(request).execute()")
            }
            "JavaScript Fetch" -> buildString {
                appendLine("const res = await fetch(\"${spec.url}\", {")
                appendLine("  method: \"${spec.method.name}\",")
                if (effectiveHeaders.isNotEmpty() || (spec.method.supportsBody && spec.body.isNotBlank())) {
                    appendLine("  headers: {")
                    if (spec.method.supportsBody && spec.body.isNotBlank()) {
                        appendLine("    \"Content-Type\": \"${spec.contentType}\",")
                    }
                    effectiveHeaders.forEach { (k, v) -> appendLine("    \"$k\": \"$v\",") }
                    appendLine("  },")
                }
                if (spec.method.supportsBody && spec.body.isNotBlank()) {
                    appendLine("  body: JSON.stringify(${spec.body}),")
                }
                appendLine("});")
                append("const data = await res.json();")
            }
            else -> buildString {
                appendLine("<?php")
                appendLine("\$ch = curl_init(\"${spec.url}\");")
                appendLine("curl_setopt(\$ch, CURLOPT_RETURNTRANSFER, true);")
                appendLine("curl_setopt(\$ch, CURLOPT_CUSTOMREQUEST, \"${spec.method.name}\");")
                if (effectiveHeaders.isNotEmpty()) {
                    val hdrs = effectiveHeaders.entries.joinToString(", ") { "\"${it.key}: ${it.value}\"" }
                    appendLine("curl_setopt(\$ch, CURLOPT_HTTPHEADER, [$hdrs]);")
                }
                if (spec.method.supportsBody && spec.body.isNotBlank()) {
                    appendLine("curl_setopt(\$ch, CURLOPT_POSTFIELDS, '${spec.body.replace("'", "\\'")}');")
                }
                appendLine("\$response = curl_exec(\$ch);")
                append("curl_close(\$ch);")
            }
        }
    }
}
