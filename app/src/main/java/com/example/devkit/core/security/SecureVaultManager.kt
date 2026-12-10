package com.example.devkit.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class VaultSecretMeta(
    val id: String,
    val label: String,
    val category: String,
    val referenceKey: String,
    val updatedAtMs: Long
)

/**
 * Hardware-backed Android Keystore AES-256-GCM credential vault.
 *
 * Secrets are never persisted to Room SQLite, SharedPreferences backups,
 * or plaintext logs. Stored encrypted in context.noBackupFilesDir.
 */
class SecureVaultManager(private val context: Context) {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "apex_devkit_vault_aes256_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val GCM_IV_BYTES = 12
        private const val VAULT_FILENAME = "apex_devkit_vault.enc"
    }

    private val vaultFile: File
        get() = File(context.noBackupFilesDir, VAULT_FILENAME)

    private var ephemeralFallbackKey: SecretKey? = null

    val isHardwareKeystoreAvailable: Boolean
        get() = runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER)
            ks.load(null)
            true
        }.getOrDefault(false)

    private fun getOrCreateMasterKey(): SecretKey {
        return runCatching {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.getOrElse {
            // Deterministic fallback only for local JVM / Robolectric test environments
            // where AndroidKeyStore provider is unavailable.
            ephemeralFallbackKey ?: run {
                val bytes = ByteArray(32)
                SecureRandom().nextBytes(bytes)
                SecretKeySpec(bytes, "AES").also { ephemeralFallbackKey = it }
            }
        }
    }

    private fun encryptPayload(plaintext: String): String {
        val key = getOrCreateMasterKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val envelope = JSONObject().apply {
            put("v", 1)
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ct", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }
        return envelope.toString()
    }

    private fun decryptPayload(encodedEnvelope: String): String {
        val envelope = JSONObject(encodedEnvelope)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val ct = Base64.decode(envelope.getString("ct"), Base64.NO_WRAP)
        require(iv.size == GCM_IV_BYTES) { "Invalid AES-GCM IV length" }
        val key = getOrCreateMasterKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    @Synchronized
    private fun loadStore(): JSONArray {
        if (!vaultFile.exists()) return JSONArray()
        return runCatching {
            val raw = vaultFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) JSONArray() else JSONArray(decryptPayload(raw))
        }.getOrElse { JSONArray() }
    }

    @Synchronized
    private fun saveStore(array: JSONArray) {
        val encrypted = encryptPayload(array.toString())
        val tmp = File(vaultFile.parentFile, "$VAULT_FILENAME.tmp")
        tmp.writeText(encrypted, Charsets.UTF_8)
        if (!tmp.renameTo(vaultFile)) {
            vaultFile.writeText(encrypted, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun listMetadata(): List<VaultSecretMeta> {
        val arr = loadStore()
        val result = mutableListOf<VaultSecretMeta>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                VaultSecretMeta(
                    id = obj.getString("id"),
                    label = obj.getString("label"),
                    category = obj.optString("category", "API Key"),
                    referenceKey = obj.getString("ref"),
                    updatedAtMs = obj.optLong("updatedAt", 0L)
                )
            )
        }
        return result.sortedByDescending { it.updatedAtMs }
    }

    fun putSecret(label: String, category: String, referenceKey: String, secretValue: String): VaultSecretMeta {
        val cleanRef = referenceKey.trim().replace(Regex("[^A-Za-z0-9_.-]"), "_")
        require(label.isNotBlank()) { "Secret label cannot be empty" }
        require(cleanRef.isNotBlank()) { "Reference key cannot be empty" }
        require(secretValue.isNotEmpty()) { "Secret value cannot be empty" }

        val arr = loadStore()
        val updated = JSONArray()
        val now = System.currentTimeMillis()
        val id = "sec_${cleanRef.lowercase()}"

        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            if (item.getString("id") != id && item.getString("ref") != cleanRef) {
                updated.put(item)
            }
        }
        updated.put(
            JSONObject().apply {
                put("id", id)
                put("label", label.trim())
                put("category", category.trim().ifEmpty { "General" })
                put("ref", cleanRef)
                put("val", secretValue)
                put("updatedAt", now)
            }
        )
        saveStore(updated)
        return VaultSecretMeta(id, label.trim(), category.trim().ifEmpty { "General" }, cleanRef, now)
    }

    fun readSecretValue(id: String): String? {
        val arr = loadStore()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            if (obj.getString("id") == id) {
                return obj.optString("val", null)
            }
        }
        return null
    }

    fun resolveReference(referenceKey: String): String? {
        val arr = loadStore()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            if (obj.getString("ref") == referenceKey) {
                return obj.optString("val", null)
            }
        }
        return null
    }

    fun deleteSecret(id: String) {
        val arr = loadStore()
        val updated = JSONArray()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            if (obj.getString("id") != id) {
                updated.put(obj)
            }
        }
        saveStore(updated)
    }
}
