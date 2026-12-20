package com.joesiri.oneds3j.core.model

/**
 * A platform-neutral message exchanged with the core runtime.
 * Timestamps are supplied by the caller to keep the core deterministic in tests.
 */
data class AssistantMessage(
    val role: MessageRole,
    val content: String,
    val timestampEpochMillis: Long
) {
    init {
        require(content.isNotBlank()) { "Message content must not be blank." }
        require(timestampEpochMillis >= 0) { "Timestamp cannot be negative." }
    }
}

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}
