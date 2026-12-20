package com.joesiri.oneds3j.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Calls the local 1DS3J bridge. The OpenAI secret stays in the bridge process,
 * never in this Android application.
 */
data class BridgeHealth(val online: Boolean, val configured: Boolean)

class OpenAiBackendClient(private val endpoint: String) {
    fun checkHealth(): BridgeHealth {
        val healthUrl = endpoint.removeSuffix("/chat").removeSuffix("/") + "/health"
        require(healthUrl.startsWith("http://127.0.0.1:") || healthUrl.startsWith("https://")) {
            "Configure a loopback or HTTPS AI backend URL."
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
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            return BridgeHealth(
                online = json.optString("status") == "ok",
                configured = json.optBoolean("configured", false)
            )
        } finally {
            connection.disconnect()
        }
    }
    fun sendMessage(message: String): String {
        require(message.isNotBlank()) { "Message cannot be empty." }
        require(endpoint.startsWith("http://127.0.0.1:") || endpoint.startsWith("https://")) {
            "Configure a loopback or HTTPS AI backend URL."
        }

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        try {
            val payload = JSONObject().put("message", message).toString()
            connection.outputStream.use { output ->
                output.write(payload.toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()

            if (status !in 200..299) {
                throw IllegalStateException(
                    json?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "AI backend request failed (HTTP $status)."
                )
            }

            return json?.optString("text")?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("AI backend returned an empty response.")
        } finally {
            connection.disconnect()
        }
    }
}
