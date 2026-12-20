package com.joesiri.oneds3j.core.engine

import com.joesiri.oneds3j.core.model.AssistantMessage

/** Storage is abstracted; implementations may later be local, encrypted, or remote. */
interface MemoryEngine {
    fun remember(message: AssistantMessage)
    fun recent(limit: Int): List<AssistantMessage>
}

/** Produces response guidance, not executable permissions or system commands. */
interface PersonalityEngine {
    fun systemGuidance(): String
}

/** Supplies relevant reference material to a response pipeline. */
interface KnowledgeEngine {
    fun search(query: String, limit: Int): List<KnowledgeItem>
}

data class KnowledgeItem(
    val id: String,
    val title: String,
    val content: String,
    val source: String
)
