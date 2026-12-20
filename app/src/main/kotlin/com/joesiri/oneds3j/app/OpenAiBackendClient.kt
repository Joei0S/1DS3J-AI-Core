package com.joesiri.oneds3j.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class BridgeHealth(val online: Boolean, val configured: Boolean)

class OpenAiBackendClient(private val endpoint: String) {
    private fun baseUrl(): String = endpoint.removeSuffix("/chat").removeSuffix("/")

    fun checkHealth(): BridgeHealth {
        val healthUrl = baseUrl() + "/health"
        require(healthUrl.startsWith("http://127.0.0.1:") || healthUrl.startsWith("https://")) {
            "Use a local loopback or HTTPS AI gateway URL."
        }
        val connection = (URL(healthUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5_000
            readTimeout = 5_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) return BridgeHealth(false, false)
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            return BridgeHealth(
                json.optString("status") == "ok",
                json.optBoolean("configured", false) || json.optBoolean("acceptsAppSecret", false)
            )
        } finally {
            connection.disconnect()
        }
    }

    fun validateApiKey(apiKey: String, model: String, provider: String = "openai"): Boolean {
        require(apiKey.isNotBlank()) { "API secret is empty." }
        require(model.isNotBlank() && model.length <= 100) { "Enter a valid model name." }
        val connection = (URL(baseUrl() + "/validate-key").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use {
                it.write(JSONObject().put("apiKey", apiKey).put("model", model)
                    .put("provider", provider).toString().toByteArray(Charsets.UTF_8))
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Provider validation failed (HTTP $status).")
            }
            return true
        } finally {
            connection.disconnect()
        }
    }

    fun sendMessage(
        message: String,
        apiKey: String,
        model: String,
        provider: String = "openai"
    ): String {
        require(message.isNotBlank()) { "Message cannot be empty." }
        require(apiKey.isNotBlank()) { "Add the selected provider's API secret in Settings." }
        require(provider in setOf("openai", "gemini", "cloud")) { "Unsupported AI provider." }
        require(endpoint.startsWith("http://127.0.0.1:") || endpoint.startsWith("https://")) {
            "Use a local loopback or HTTPS AI gateway URL."
        }

        val connection = (URL(baseUrl() + "/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val payload = JSONObject()
                .put("message", message)
                .put("apiKey", apiKey)
                .put("model", model)
                .put("provider", provider)
                .toString()
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            if (status !in 200..299) {
                throw IllegalStateException(
                    json?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "AI gateway request failed (HTTP $status)."
                )
            }
            return json?.optString("text")?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("AI gateway returned an empty response.")
        } finally {
            connection.disconnect()
        }
    }

    fun sendHybridMessage(
        message: String,
        mode: String,
        activeProvider: String,
        providers: List<AiProviderCredential>
    ): String {
        require(mode in setOf("auto", "manual", "all")) { "Unsupported AI mode." }
        require(providers.isNotEmpty()) { "Configure at least one AI provider in Settings." }
        require(endpoint.startsWith("http://127.0.0.1:") || endpoint.startsWith("https://")) {
            "Use a local loopback or HTTPS AI gateway URL."
        }
        val payload = JSONObject()
            .put("message", message)
            .put("mode", mode)
            .put("provider", activeProvider)
        val items = org.json.JSONArray()
        providers.forEach { item ->
            items.put(JSONObject()
                .put("provider", item.provider)
                .put("apiKey", item.apiKey)
                .put("model", item.model))
        }
        payload.put("providers", items)
        val connection = (URL(baseUrl() + "/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            if (status !in 200..299) {
                throw IllegalStateException(json?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "Hybrid AI request failed (HTTP $status).")
            }
            return json?.optString("text")?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Hybrid AI returned an empty response.")
        } finally {
            connection.disconnect()
        }
    }
}

data class AiProviderCredential(
    val provider: String,
    val apiKey: String,
    val model: String
)
