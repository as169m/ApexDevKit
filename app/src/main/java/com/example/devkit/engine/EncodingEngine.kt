package com.example.devkit.engine

import java.net.URLDecoder
import java.net.URLEncoder

enum class EncodingFormat(val label: String) {
    BASE64("Base64"),
    BASE64_URL("Base64URL"),
    URL("URL Percent"),
    HTML("HTML Entities"),
    UNICODE("Unicode \\uXXXX"),
    HEX("Hexadecimal"),
    BINARY("Binary (8-bit)"),
    JSON_ESCAPE("JSON String")
}

object EncodingEngine {

    fun encode(input: String, format: EncodingFormat): Result<String> = runCatching {
        val bytes = input.toByteArray(Charsets.UTF_8)
        when (format) {
            EncodingFormat.BASE64 -> Base64Codec.encode(bytes, urlSafe = false, pad = true)
            EncodingFormat.BASE64_URL -> Base64Codec.encode(bytes, urlSafe = true, pad = false)
            EncodingFormat.URL -> URLEncoder.encode(input, "UTF-8").replace("+", "%20")
            EncodingFormat.HTML -> encodeHtmlEntities(input)
            EncodingFormat.UNICODE -> input.map { ch ->
                if (ch.code in 32..126) ch.toString() else "\\u%04x".format(ch.code)
            }.joinToString("")
            EncodingFormat.HEX -> bytes.joinToString("") { "%02x".format(it) }
            EncodingFormat.BINARY -> bytes.joinToString(" ") { b ->
                Integer.toBinaryString(b.toInt() and 0xFF).padStart(8, '0')
            }
            EncodingFormat.JSON_ESCAPE -> escapeJsonString(input)
        }
    }

    fun decode(input: String, format: EncodingFormat): Result<String> = runCatching {
        val trimmed = input.trim()
        when (format) {
            EncodingFormat.BASE64 -> String(Base64Codec.decode(trimmed), Charsets.UTF_8)
            EncodingFormat.BASE64_URL -> String(Base64Codec.decode(trimmed), Charsets.UTF_8)
            EncodingFormat.URL -> URLDecoder.decode(input, "UTF-8")
            EncodingFormat.HTML -> decodeHtmlEntities(input)
            EncodingFormat.UNICODE -> decodeUnicodeEscapes(input)
            EncodingFormat.HEX -> {
                val cleaned = trimmed.replace(Regex("[\\s:_-]+"), "").removePrefix("0x")
                require(cleaned.length % 2 == 0) { "Hex input must have an even number of digits." }
                val out = ByteArray(cleaned.length / 2) { i ->
                    cleaned.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
                String(out, Charsets.UTF_8)
            }
            EncodingFormat.BINARY -> {
                val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
                val out = ByteArray(tokens.size) { i ->
                    require(tokens[i].matches(Regex("^[01]{1,8}$"))) { "Invalid binary byte: ${tokens[i]}" }
                    tokens[i].toInt(2).toByte()
                }
                String(out, Charsets.UTF_8)
            }
            EncodingFormat.JSON_ESCAPE -> unescapeJsonString(input)
        }
    }

    fun inspectUtf8(input: String): String {
        val bytes = input.toByteArray(Charsets.UTF_8)
        val hexBytes = bytes.take(64).joinToString(" ") { "%02X".format(it) }
        val codePoints = input.codePoints().toArray()
        val cpSummary = codePoints.take(24).joinToString(" ") { "U+%04X".format(it) }
        return buildString {
            appendLine("Chars (UTF-16): ${input.length}  |  Code points: ${codePoints.size}  |  UTF-8 bytes: ${bytes.size}")
            appendLine("Hex bytes: $hexBytes${if (bytes.size > 64) " …" else ""}")
            append("Code points: $cpSummary${if (codePoints.size > 24) " …" else ""}")
        }
    }

    private fun encodeHtmlEntities(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    private fun decodeHtmlEntities(input: String): String {
        val named = input
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
        return Regex("&#(x?[0-9A-Fa-f]+);").replace(named) { m ->
            val raw = m.groupValues[1]
            val code = if (raw.startsWith("x", ignoreCase = true)) {
                raw.drop(1).toIntOrNull(16)
            } else {
                raw.toIntOrNull(10)
            }
            if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else m.value
        }
    }

    private fun decodeUnicodeEscapes(input: String): String {
        return Regex("\\\\u([0-9A-Fa-f]{4})").replace(input) { m ->
            m.groupValues[1].toInt(16).toChar().toString()
        }
    }

    private fun escapeJsonString(input: String): String = buildString {
        for (ch in input) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }

    private fun unescapeJsonString(input: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < input.length) {
            if (input[i] == '\\' && i + 1 < input.length) {
                when (val next = input[i + 1]) {
                    '\\' -> { sb.append('\\'); i += 2 }
                    '"' -> { sb.append('"'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'b' -> { sb.append('\b'); i += 2 }
                    'f' -> { sb.append('\u000C'); i += 2 }
                    'u' -> if (i + 5 < input.length) {
                        val hex = input.substring(i + 2, i + 6)
                        sb.append(hex.toInt(16).toChar())
                        i += 6
                    } else {
                        sb.append(next); i += 2
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(input[i])
                i++
            }
        }
        return sb.toString()
    }
}
