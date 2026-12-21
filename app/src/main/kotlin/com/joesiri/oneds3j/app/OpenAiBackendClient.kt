package com.joesiri.oneds3j.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

data class BridgeHealth(val online: Boolean, val configured: Boolean)

/**
 * Provider client used directly by Android. OpenAI and Gemini requests use HTTPS
 * and do not depend on a separately running Termux process or localhost bridge.
 * API keys are supplied from ApiSecretStore at request time and are never logged.
 */
class OpenAiBackendClient(private val optionalBridgeEndpoint: String) {
    fun checkHealth(): BridgeHealth {
        val endpoint = optionalBridgeEndpoint.removeSuffix("/chat").removeSuffix("/") + "/health"
        if (!endpoint.startsWith("http://127.0.0.1:") && !endpoint.startsWith("https://")) {
            return BridgeHealth(false, false)
        }
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"; connectTimeout = 2500; readTimeout = 2500
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) BridgeHealth(false, false)
            else {
                val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                BridgeHealth(json.optString("status") == "ok", json.optBoolean("acceptsAppSecret"))
            }
        } finally { connection.disconnect() }
    }

    fun validateApiKey(apiKey: String, model: String, provider: String = "openai"): Boolean {
        require(apiKey.isNotBlank()) { "API key is empty." }
        require(model.isNotBlank()) { "Model ID is empty." }
        val answer = requestProvider(provider, apiKey, model, "Reply with exactly: 1DS3J connected.", 32)
        require(answer.isNotBlank()) { "The provider returned an empty validation response." }
        return true
    }

    fun sendMessage(message: String, apiKey: String, model: String, provider: String = "openai"): String {
        require(message.isNotBlank()) { "Message cannot be empty." }
        return requestProvider(provider, apiKey, model, message, 900)
    }

    fun sendHybridMessage(
        message: String,
        mode: String,
        activeProvider: String,
        providers: List<AiProviderCredential>
    ): String {
        require(message.isNotBlank()) { "Message cannot be empty." }
        require(providers.isNotEmpty()) { "Save and test an OpenAI or Gemini API key in Settings." }
        val usable = providers.filter { it.apiKey.isNotBlank() && it.model.isNotBlank() }
        require(usable.isNotEmpty()) { "No valid provider configuration was found." }

        return when (mode) {
            "manual" -> {
                val selected = usable.firstOrNull { it.provider == activeProvider }
                    ?: throw IllegalStateException("No saved key for selected provider: $activeProvider.")
                requestProvider(selected.provider, selected.apiKey, selected.model, message, 900)
            }
            "all" -> {
                require(usable.size > 1) { "Compare all needs at least two configured providers." }
                val pool = Executors.newFixedThreadPool(usable.size.coerceAtMost(3))
                try {
                    val futures = usable.map { item ->
                        pool.submit<Pair<String, String>> {
                            item.provider to requestProvider(item.provider, item.apiKey, item.model, message, 900)
                        }
                    }
                    val results = futures.mapNotNull { future ->
                        runCatching { future.get(100, TimeUnit.SECONDS) }.getOrNull()
                    }
                    require(results.isNotEmpty()) { "Every provider request failed. Check keys, model IDs, internet, and quotas." }
                    results.joinToString("\n\n──────────────\n\n") { (provider, answer) ->
                        "[${provider.uppercase()}]\n$answer"
                    }
                } finally { pool.shutdownNow() }
            }
            else -> {
                val coding = Regex("\\b(code|coding|program|debug|kotlin|java|javascript|python|compile|build)\\b", RegexOption.IGNORE_CASE).containsMatchIn(message)
                val preference = if (coding) listOf("openai", "gemini") else listOf("gemini", "openai")
                val ordered = preference.mapNotNull { name -> usable.firstOrNull { it.provider == name } }
                val candidates = ordered.ifEmpty { listOf(usable.first()) }
                var lastError: Exception? = null
                for (item in candidates) {
                    try {
                        return requestProvider(item.provider, item.apiKey, item.model, message, 900)
                    } catch (error: Exception) { lastError = error }
                }
                throw IllegalStateException(lastError?.message ?: "All configured providers failed.")
            }
        }
    }

    private fun requestProvider(provider: String, apiKey: String, model: String, prompt: String, maxTokens: Int): String {
        require(apiKey.isNotBlank()) { "API key is empty." }
        require(model.isNotBlank() && model.length <= 100) { "Enter a valid model ID." }
        val answer = when (provider.lowercase()) {
            "openai" -> callOpenAI(apiKey, model, prompt, maxTokens)
            "gemini" -> callGemini(apiKey, model, prompt, maxTokens)
            "cloud" -> throw IllegalStateException("Cloud Gateway is not connected in this mobile build yet. Choose OpenAI or Gemini.")
            else -> throw IllegalArgumentException("Unsupported provider: $provider")
        }
        return answer.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("The provider accepted the request but returned no text. Try a different supported model.")
    }

    private fun callOpenAI(key: String, model: String, prompt: String, maxTokens: Int): String {
        val body = JSONObject()
            .put("model", model)
            .put("instructions", "You are 1DS3J, a helpful personal AI assistant. Be honest, clear, respectful, and concise. Never claim to perform device actions unless they actually happened.")
            .put("input", prompt)
            .put("max_output_tokens", maxTokens)
            .put("store", false)
        val json = httpsJson(
            "https://api.openai.com/v1/responses",
            mapOf("Authorization" to "Bearer $key"),
            body
        )
        val output = json.optJSONArray("output") ?: return json.optString("output_text")
        val parts = mutableListOf<String>()
        for (i in 0 until output.length()) {
            val content = output.optJSONObject(i)?.optJSONArray("content") ?: continue
            for (j in 0 until content.length()) {
                val item = content.optJSONObject(j) ?: continue
                if (item.optString("type") == "output_text") parts += item.optString("text")
            }
        }
        return parts.joinToString("\n").trim().ifBlank { json.optString("output_text") }
    }

    private fun callGemini(key: String, model: String, prompt: String, maxTokens: Int): String {
        val safeModel = URLEncoder.encode(model, "UTF-8")
        val body = JSONObject()
            .put("contents", org.json.JSONArray().put(
                JSONObject().put("role", "user").put("parts", org.json.JSONArray().put(JSONObject().put("text", prompt)))
            ))
            .put("generationConfig", JSONObject().put("maxOutputTokens", maxTokens))
        val json = httpsJson(
            "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent",
            mapOf("x-goog-api-key" to key),
            body
        )
        val candidates = json.optJSONArray("candidates") ?: return ""
        val output = mutableListOf<String>()
        for (i in 0 until candidates.length()) {
            val parts = candidates.optJSONObject(i)?.optJSONObject("content")?.optJSONArray("parts") ?: continue
            for (j in 0 until parts.length()) output += parts.optJSONObject(j)?.optString("text").orEmpty()
        }
        return output.joinToString("").trim()
    }

    private fun httpsJson(url: String, headers: Map<String, String>, body: JSONObject): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            headers.forEach { (name, value) -> setRequestProperty(name, value) }
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(responseText) }.getOrNull()
            if (status !in 200..299) {
                val providerMessage = json?.optJSONObject("error")?.optString("message")
                    ?: json?.optString("message")
                val message = when (status) {
                    400 -> providerMessage?.takeIf { it.isNotBlank() } ?: "The provider rejected the model or request. Check the model ID."
                    401, 403 -> "The provider rejected this key or its permissions. Replace the saved key."
                    404 -> "Model or endpoint not found. Check the model ID."
                    429 -> "Provider quota or rate limit reached. Check billing/quota before retrying."
                    else -> providerMessage?.takeIf { it.isNotBlank() } ?: "Provider request failed (HTTP $status)."
                }
                throw IllegalStateException(message)
            }
            return json ?: throw IllegalStateException("The provider returned invalid JSON.")
        } finally { connection.disconnect() }
    }
}

data class AiProviderCredential(val provider: String, val apiKey: String, val model: String)
