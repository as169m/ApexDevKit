package com.example.devkit.engine

/**
 * RFC 4648 pure-Kotlin Base64 & Base64URL codec.
 * Compatible with Android API 24+ and standard JVM unit tests without desugaring.
 */
object Base64Codec {
    private const val STD_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private const val URL_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private val decodeTable = IntArray(128) { -1 }.apply {
        for (i in STD_ALPHABET.indices) this[STD_ALPHABET[i].code] = i
        this['-'.code] = 62
        this['_'.code] = 63
    }

    fun encode(bytes: ByteArray, urlSafe: Boolean = false, pad: Boolean = !urlSafe): String {
        val alphabet = if (urlSafe) URL_ALPHABET else STD_ALPHABET
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(alphabet[(triple ushr 18) and 0x3F])
            sb.append(alphabet[(triple ushr 12) and 0x3F])
            if (hasB1) {
                sb.append(alphabet[(triple ushr 6) and 0x3F])
            } else if (pad) {
                sb.append('=')
            }
            if (hasB2) {
                sb.append(alphabet[triple and 0x3F])
            } else if (pad) {
                sb.append('=')
            }
            i += 3
        }
        return sb.toString()
    }

    fun decode(input: String): ByteArray {
        val cleaned = input.filter { !it.isWhitespace() }
        if (cleaned.isEmpty()) return ByteArray(0)
        val noPad = cleaned.trimEnd('=')
        val out = ByteArray((noPad.length * 3) / 4)
        var outIdx = 0
        var buffer = 0
        var bits = 0
        for (ch in noPad) {
            val code = ch.code
            val value = if (code in 0..127) decodeTable[code] else -1
            require(value >= 0) { "Invalid Base64 character: '$ch'" }
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                if (outIdx < out.size) {
                    out[outIdx++] = ((buffer ushr bits) and 0xFF).toByte()
                }
            }
        }
        return out.copyOf(outIdx)
    }
}
