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

/** Per-provider AES-GCM secrets encrypted with a key held by Android Keystore. */
class ApiSecretStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("secure_ai_config", Context.MODE_PRIVATE)

    init {
        // Migrate the original OpenAI-only encrypted entry without decrypting or exposing it.
        if (prefs.contains("api_key_cipher") && !prefs.contains(cipherKey(PROVIDER_OPENAI))) {
            prefs.edit()
                .putString(cipherKey(PROVIDER_OPENAI), prefs.getString("api_key_cipher", null))
                .putString(ivKey(PROVIDER_OPENAI), prefs.getString("api_key_iv", null))
                .putString(modelKey(PROVIDER_OPENAI), prefs.getString("api_model", "gpt-4.1-mini"))
                .remove("api_key_cipher")
                .remove("api_key_iv")
                .remove("api_model")
                .apply()
        }
    }

    var activeProvider: String
        get() = prefs.getString(KEY_PROVIDER, PROVIDER_OPENAI) ?: PROVIDER_OPENAI
        set(value) {
            val clean = value.lowercase().trim()
            require(clean in PROVIDERS) { "Unsupported AI provider." }
            prefs.edit().putString(KEY_PROVIDER, clean).apply()
        }

    fun keyFor(provider: String): String {
        val safe = normalize(provider)
        return decrypt(prefs.getString(cipherKey(safe), null), prefs.getString(ivKey(safe), null))
    }

    fun saveKey(provider: String, value: String) {
        val safe = normalize(provider)
        val clean = value.trim()
        if (clean.isEmpty()) {
            clearKey(safe)
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(ivKey(safe), Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(cipherKey(safe), Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    fun modelFor(provider: String): String {
        val safe = normalize(provider)
        val fallback = if (safe == PROVIDER_GEMINI) "gemini-3.8-flash" else "gpt-4.1-mini"
        val saved = prefs.getString(modelKey(safe), null)
        if (safe == PROVIDER_GEMINI && (saved == null || saved == "gemini-2.0-flash")) {
            prefs.edit().putString(modelKey(safe), fallback).apply()
            return fallback
        }
        return saved ?: fallback
    }

    fun saveModel(provider: String, model: String) {
        require(model.isNotBlank() && model.length <= 100) { "Enter a valid model name." }
        prefs.edit().putString(modelKey(normalize(provider)), model.trim()).apply()
    }

    // Compatibility with the original OpenAI-only app version.
    var apiKey: String
        get() = keyFor(PROVIDER_OPENAI)
        set(value) = saveKey(PROVIDER_OPENAI, value)

    var model: String
        get() = modelFor(PROVIDER_OPENAI)
        set(value) = saveModel(PROVIDER_OPENAI, value)

    fun clearKey(provider: String) {
        val safe = normalize(provider)
        prefs.edit().remove(cipherKey(safe)).remove(ivKey(safe)).apply()
    }

    fun clear() = clearKey(PROVIDER_OPENAI)

    private fun normalize(provider: String): String {
        val safe = provider.lowercase().trim()
        require(safe in PROVIDERS) { "Unsupported AI provider." }
        return safe
    }

    private fun decrypt(cipherText: String?, ivText: String?): String {
        if (cipherText.isNullOrBlank() || ivText.isNullOrBlank()) return ""
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(ivText, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(cipherText, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) {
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

    private fun cipherKey(provider: String) = "secret_${provider}_cipher"
    private fun ivKey(provider: String) = "secret_${provider}_iv"
    private fun modelKey(provider: String) = "model_${provider}"

    companion object {
        const val PROVIDER_OPENAI = "openai"
        const val PROVIDER_GEMINI = "gemini"
        const val PROVIDER_CLOUD = "cloud"
        val PROVIDERS = setOf(PROVIDER_OPENAI, PROVIDER_GEMINI, PROVIDER_CLOUD)
        private const val ALIAS = "1ds3j_api_secret_key"
        private const val KEY_PROVIDER = "active_ai_provider"
    }
}
