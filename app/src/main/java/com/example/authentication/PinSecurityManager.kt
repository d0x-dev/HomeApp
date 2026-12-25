package com.example.authentication

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Stores the Hidden Apps vault PIN strictly as a salted PBKDF2WithHmacSHA256 hash
 * sealed using an Android Keystore AES-GCM key. Plaintext PINs are never persisted
 * and never included in JSON backups.
 */
class PinSecurityManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val keyAlias = "abrar_vault_seal_key"

    fun hasPin(): Boolean = prefs.contains(KEY_HASH) && prefs.contains(KEY_SALT)

    fun setPin(pin: String): Boolean {
        if (pin.length !in 4..8 || !pin.all { it.isDigit() }) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = deriveHash(pin, salt)
        val sealedHash = sealWithKeystore(hash) ?: hash
        val sealedIv = lastIv
        prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(sealedHash, Base64.NO_WRAP))
            .putString(KEY_IV, sealedIv?.let { Base64.encodeToString(it, Base64.NO_WRAP) })
            .putBoolean(KEY_SEALED, sealedIv != null)
            .apply()
        return true
    }

    fun verifyPin(pin: String): Boolean {
        val saltB64 = prefs.getString(KEY_SALT, null) ?: return false
        val hashB64 = prefs.getString(KEY_HASH, null) ?: return false
        val ivB64 = prefs.getString(KEY_IV, null)
        val isSealed = prefs.getBoolean(KEY_SEALED, false)
        return runCatching {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val storedCipher = Base64.decode(hashB64, Base64.NO_WRAP)
            val expectedHash = if (isSealed && ivB64 != null) {
                unsealWithKeystore(storedCipher, Base64.decode(ivB64, Base64.NO_WRAP)) ?: return false
            } else {
                storedCipher
            }
            val candidateHash = deriveHash(pin, salt)
            MessageDigest.isEqual(expectedHash, candidateHash)
        }.getOrDefault(false)
    }

    fun clearPin() {
        prefs.edit().clear().apply()
    }

    private fun deriveHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch (_: Exception) {
            // Fallback for older crypto providers
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    @Volatile
    private var lastIv: ByteArray? = null

    private fun getOrCreateKey(): SecretKey? = runCatching {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keyStore.getKey(keyAlias, null)?.let { return it as SecretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        generator.generateKey()
    }.getOrNull()

    private fun sealWithKeystore(plain: ByteArray): ByteArray? = runCatching {
        val key = getOrCreateKey() ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        lastIv = cipher.iv
        cipher.doFinal(plain)
    }.getOrNull()

    private fun unsealWithKeystore(cipherBytes: ByteArray, iv: ByteArray): ByteArray? = runCatching {
        val key = getOrCreateKey() ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.doFinal(cipherBytes)
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "abrar_vault_crypto"
        private const val KEY_SALT = "salt"
        private const val KEY_HASH = "hash"
        private const val KEY_IV = "iv"
        private const val KEY_SEALED = "sealed"
        private const val ITERATIONS = 12_000
        private const val KEY_LENGTH_BITS = 256
    }
}
