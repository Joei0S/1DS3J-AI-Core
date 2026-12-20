package com.joesiri.oneds3j.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** AES-GCM encrypted API secret storage backed by Android Keystore. */
class ApiSecretStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("secure_ai_config", Context.MODE_PRIVATE)

    var apiKey: String
        get() = decrypt(prefs.getString(KEY_CIPHER, null), prefs.getString(KEY_IV, null))
        set(value) {
            val clean = value.trim()
            if (clean.isEmpty()) {
                prefs.edit().remove(KEY_CIPHER).remove(KEY_IV).apply()
            } else {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, secretKey())
                val encrypted = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
                prefs.edit()
                    .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                    .putString(KEY_CIPHER, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .apply()
            }
        }

    var model: String
        get() = prefs.getString(KEY_MODEL, "gpt-4.1-mini") ?: "gpt-4.1-mini"
        set(value) { prefs.edit().putString(KEY_MODEL, value.trim()).apply() }

    fun clear() {
        prefs.edit().remove(KEY_CIPHER).remove(KEY_IV).apply()
    }

    private fun decrypt(cipherText: String?, ivText: String?): String {
        if (cipherText.isNullOrBlank() || ivText.isNullOrBlank()) return ""
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(ivText, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(cipherText, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) {
            clear()
            ""
        }
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(
            ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    companion object {
        private const val ALIAS = "1ds3j_api_secret_key"
        private const val KEY_CIPHER = "api_key_cipher"
        private const val KEY_IV = "api_key_iv"
        private const val KEY_MODEL = "api_model"
    }
}
