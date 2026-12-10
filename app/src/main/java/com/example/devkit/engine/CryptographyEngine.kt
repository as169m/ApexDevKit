package com.example.devkit.engine

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.ln

enum class HashAlgorithm(val jcaName: String, val label: String, val isLegacy: Boolean = false) {
    SHA256("SHA-256", "SHA-256"),
    SHA384("SHA-384", "SHA-384"),
    SHA512("SHA-512", "SHA-512"),
    SHA1("SHA-1", "SHA-1 (Legacy Checksum Only)", isLegacy = true),
    MD5("MD5", "MD5 (Legacy Checksum Only)", isLegacy = true)
}

object CryptographyEngine {
    private val secureRandom = SecureRandom()
    private const val PBKDF2_ITERATIONS = 100_000
    private const val SALT_BYTES = 16
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun hash(input: String, algorithm: HashAlgorithm): String {
        val digest = MessageDigest.getInstance(algorithm.jcaName)
        return digest.digest(input.toByteArray(Charsets.UTF_8)).toHex()
    }

    fun computeAllHashes(input: String): Map<HashAlgorithm, String> =
        HashAlgorithm.entries.associateWith { hash(input, it) }

    fun hmac(input: String, secret: String, jcaAlg: String = "HmacSHA256"): Result<String> = runCatching {
        require(secret.isNotEmpty()) { "HMAC secret cannot be empty." }
        val mac = Mac.getInstance(jcaAlg)
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), jcaAlg))
        mac.doFinal(input.toByteArray(Charsets.UTF_8)).toHex()
    }

    fun verifyChecksumConstantTime(expectedHex: String, actualHex: String): Boolean {
        val a = expectedHex.trim().lowercase().toByteArray(Charsets.UTF_8)
        val b = actualHex.trim().lowercase().toByteArray(Charsets.UTF_8)
        return a.isNotEmpty() && MessageDigest.isEqual(a, b)
    }

    fun generateUuidV4(): String = UUID.randomUUID().toString()

    fun generateUlid(timestampMs: Long = System.currentTimeMillis()): String {
        val alphabet = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
        val chars = CharArray(26)
        var t = timestampMs
        for (i in 9 downTo 0) {
            chars[i] = alphabet[(t and 31L).toInt()]
            t = t ushr 5
        }
        val rand = ByteArray(10)
        secureRandom.nextBytes(rand)
        var bitBuf = 0
        var bits = 0
        var outIdx = 10
        for (b in rand) {
            bitBuf = (bitBuf shl 8) or (b.toInt() and 0xFF)
            bits += 8
            while (bits >= 5 && outIdx < 26) {
                bits -= 5
                chars[outIdx++] = alphabet[(bitBuf ushr bits) and 31]
            }
        }
        return String(chars)
    }

    fun generateApiKey(prefix: String = "apex_live_", byteLength: Int = 24): String {
        val bytes = ByteArray(byteLength.coerceIn(16, 64))
        secureRandom.nextBytes(bytes)
        val body = Base64Codec.encode(bytes, urlSafe = true, pad = false)
        return "$prefix$body"
    }

    data class PasswordResult(val password: String, val entropyBits: Double)

    fun generatePassword(
        length: Int = 20,
        includeUpper: Boolean = true,
        includeLower: Boolean = true,
        includeDigits: Boolean = true,
        includeSymbols: Boolean = true
    ): PasswordResult {
        val len = length.coerceIn(8, 128)
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val digits = "23456789"
        val symbols = "!@#\$%^&*()-_=+[]{}?"

        val pool = StringBuilder()
        val guaranteed = mutableListOf<Char>()
        if (includeUpper) { pool.append(upper); guaranteed.add(upper[secureRandom.nextInt(upper.length)]) }
        if (includeLower) { pool.append(lower); guaranteed.add(lower[secureRandom.nextInt(lower.length)]) }
        if (includeDigits) { pool.append(digits); guaranteed.add(digits[secureRandom.nextInt(digits.length)]) }
        if (includeSymbols) { pool.append(symbols); guaranteed.add(symbols[secureRandom.nextInt(symbols.length)]) }

        val effectivePool = if (pool.isEmpty()) lower + digits else pool.toString()
        val chars = CharArray(len)
        for (i in guaranteed.indices) {
            if (i < len) chars[i] = guaranteed[i]
        }
        for (i in guaranteed.size until len) {
            chars[i] = effectivePool[secureRandom.nextInt(effectivePool.length)]
        }
        // Fisher-Yates shuffle with SecureRandom
        for (i in len - 1 downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        val entropy = len * (ln(effectivePool.length.toDouble()) / ln(2.0))
        return PasswordResult(String(chars), entropy)
    }

    /**
     * Encrypts plaintext with AES-256-GCM using PBKDF2-HMAC-SHA256 derived key + random salt & 96-bit IV.
     * Output format: v1:<base64url(salt)>:<base64url(iv)>:<base64url(ciphertext+tag)>
     */
    fun encryptAesGcm(plaintext: String, passphrase: String): Result<String> = runCatching {
        require(passphrase.length >= 6) { "Passphrase must be at least 6 characters." }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        "v1:${Base64Codec.encode(salt, urlSafe = true, pad = false)}:${Base64Codec.encode(iv, urlSafe = true, pad = false)}:${Base64Codec.encode(ct, urlSafe = true, pad = false)}"
    }

    fun decryptAesGcm(encodedPayload: String, passphrase: String): Result<String> = runCatching {
        val parts = encodedPayload.trim().split(":")
        require(parts.size == 4 && parts[0] == "v1") { "Expected AES-GCM payload format v1:salt:iv:ciphertext" }
        val salt = Base64Codec.decode(parts[1])
        val iv = Base64Codec.decode(parts[2])
        val ct = Base64Codec.decode(parts[3])
        require(iv.size == GCM_IV_BYTES) { "Invalid GCM nonce length" }
        val key = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
