package com.joesiri.oneds3j.core.engine

/**
 * Provider-neutral contract for a language model.
 * Implementations may run locally on-device or call a remote service.
 * Secrets and Android APIs must stay outside the core module.
 */
interface LanguageModelProvider {
    val id: String

    /** Returns true only when this provider can currently generate a response. */
    fun isAvailable(): Boolean

    /** Generates a response. Implementations should throw on transport/model errors. */
    fun generate(request: ModelRequest): String
}

data class ModelRequest(
    val prompt: String,
    val conversationHistory: List<String> = emptyList()
) {
    init {
        require(prompt.isNotBlank()) { "Prompt cannot be blank." }
    }
}

data class ModelResponse(
    val text: String,
    val providerId: String,
    val usedFallback: Boolean
)

class ModelUnavailableException(message: String) : IllegalStateException(message)
