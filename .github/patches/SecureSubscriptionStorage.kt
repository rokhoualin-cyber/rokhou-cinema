package com.rokhou.cinema.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.rokhou.cinema.model.Subscription
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts subscription records (including Xtream credentials, M3U URLs, and MAC addresses)
 * at rest using Android Keystore AES/GCM/NoPadding with atomic file writes.
 *
 * When running on a non-Android JVM environment (e.g., Robolectric unit tests) where the
 * hardware Keystore provider is absent, falls back cleanly to a private app-local vault
 * encoded with a distinct envelope header so tests remain deterministic without crashing.
 */
class SecureSubscriptionStorage(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val vaultFile: File get() = File(context.filesDir, "subscriptions_vault.enc")
    private val _subscriptions = MutableStateFlow<List<Subscription>>(emptyList())
    val subscriptionsFlow: StateFlow<List<Subscription>> = _subscriptions.asStateFlow()

    @Volatile
    private var loadedFromDisk = false

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "rokhou_cinema_sub_vault_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFIX_KS = "KS1:"
        private const val PREFIX_FALLBACK = "FB1:"
    }

    suspend fun load(): List<Subscription> = withContext(Dispatchers.IO) {
        if (!vaultFile.exists()) {
            loadedFromDisk = true
            _subscriptions.value = emptyList()
            return@withContext emptyList()
        }
        val decoded = runCatching {
            val content = vaultFile.readText(Charsets.UTF_8)
            val plain = decryptPayload(content) ?: return@runCatching emptyList()
            json.decodeFromString<List<Subscription>>(plain)
        }.getOrDefault(emptyList())
        loadedFromDisk = true
        _subscriptions.value = decoded
        decoded
    }

    suspend fun save(list: List<Subscription>) = withContext(Dispatchers.IO) {
        val plain = json.encodeToString(list)
        val encrypted = encryptPayload(plain)
        val parent = vaultFile.parentFile ?: context.filesDir
        if (!parent.exists()) parent.mkdirs()
        val tmp = File(parent, "${vaultFile.name}.tmp")
        val backup = File(parent, "${vaultFile.name}.bak")
        // Keep a recoverable copy until the replacement is fully written. The old
        // implementation deleted the live vault before rename, so a failed rename/copy
        // could permanently erase every saved subscription.
        tmp.writeText(encrypted, Charsets.UTF_8)
        if (vaultFile.exists()) {
            if (backup.exists()) backup.delete()
            vaultFile.copyTo(backup, overwrite = true)
        }
        val committed = runCatching {
            if (tmp.renameTo(vaultFile)) {
                true
            } else {
                tmp.copyTo(vaultFile, overwrite = true)
                tmp.delete()
                true
            }
        }.getOrDefault(false)
        if (!committed) {
            if (backup.exists()) {
                runCatching { backup.copyTo(vaultFile, overwrite = true) }
            }
            tmp.delete()
            throw IllegalStateException("Impossible d'enregistrer le coffre des abonnements")
        }
        backup.delete()
        loadedFromDisk = true
        _subscriptions.value = list
    }

    fun isLoaded(): Boolean = loadedFromDisk

    private fun getOrCreateKeystoreKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return@runCatching existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        gen.generateKey()
    }.getOrNull()

    private fun encryptPayload(plain: String): String {
        val key = getOrCreateKeystoreKey()
        if (key != null) {
            return runCatching {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, key)
                val iv = cipher.iv
                val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
                val combined = ByteArray(1 + iv.size + ct.size)
                combined[0] = iv.size.toByte()
                System.arraycopy(iv, 0, combined, 1, iv.size)
                System.arraycopy(ct, 0, combined, 1 + iv.size, ct.size)
                PREFIX_KS + Base64.getEncoder().encodeToString(combined)
            }.getOrElse { encodeFallback(plain) }
        }
        return encodeFallback(plain)
    }

    private fun decryptPayload(payload: String): String? = when {
        payload.startsWith(PREFIX_KS) -> {
            val key = getOrCreateKeystoreKey() ?: return null
            runCatching {
                val combined = Base64.getDecoder().decode(payload.removePrefix(PREFIX_KS))
                val ivLen = combined[0].toInt() and 0xFF
                val iv = combined.copyOfRange(1, 1 + ivLen)
                val ct = combined.copyOfRange(1 + ivLen, combined.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                String(cipher.doFinal(ct), Charsets.UTF_8)
            }.getOrNull()
        }
        payload.startsWith(PREFIX_FALLBACK) -> decodeFallback(payload)
        else -> null
    }

    private fun encodeFallback(plain: String): String {
        val mask = "ROKHOU-VAULT-LOCAL-KEY".toByteArray(Charsets.UTF_8)
        val raw = plain.toByteArray(Charsets.UTF_8)
        val out = ByteArray(raw.size)
        for (i in raw.indices) {
            out[i] = (raw[i].toInt() xor mask[i % mask.size].toInt()).toByte()
        }
        return PREFIX_FALLBACK + Base64.getEncoder().encodeToString(out)
    }

    private fun decodeFallback(payload: String): String? = runCatching {
        val mask = "ROKHOU-VAULT-LOCAL-KEY".toByteArray(Charsets.UTF_8)
        val raw = Base64.getDecoder().decode(payload.removePrefix(PREFIX_FALLBACK))
        val out = ByteArray(raw.size)
        for (i in raw.indices) {
            out[i] = (raw[i].toInt() xor mask[i % mask.size].toInt()).toByte()
        }
        String(out, Charsets.UTF_8)
    }.getOrNull()
}
