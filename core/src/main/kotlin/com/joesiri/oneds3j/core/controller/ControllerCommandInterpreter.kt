package com.joesiri.oneds3j.core.controller

enum class AppDestination {
    HOME, CHAT, CONTROL, LAB, SETTINGS
}

data class ControllerResult(
    val understood: Boolean,
    val destination: AppDestination? = null,
    val message: String
)

/**
 * Deterministic first-stage interpreter for safe, in-app navigation.
 * It never accesses Android settings, other apps, microphone, or device controls.
 */
class ControllerCommandInterpreter {
    fun interpret(command: String): ControllerResult {
        val normalized = command.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .removePolitePrefix()

        val destination = when {
            normalized.matchesAlias("home", "open home", "go home", "go to home", "show home", "take me home") ->
                AppDestination.HOME

            normalized.matchesAlias(
                "chat", "open chat", "go to chat", "show chat", "start chat",
                "take me to chat", "switch to chat", "navigate to chat"
            ) -> AppDestination.CHAT

            normalized.matchesAlias(
                "control", "open control", "go to control", "show control",
                "control center", "open control center", "take me to control"
            ) -> AppDestination.CONTROL

            normalized.matchesAlias(
                "lab", "open lab", "open ai lab", "go to lab", "go to ai lab",
                "show ai lab", "take me to ai lab", "switch to ai lab"
            ) -> AppDestination.LAB

            normalized.matchesAlias(
                "settings", "open settings", "go to settings", "show settings",
                "take me to settings", "switch to settings", "navigate to settings"
            ) -> AppDestination.SETTINGS

            else -> null
        }

        return if (destination != null) {
            ControllerResult(
                understood = true,
                destination = destination,
                message = "Command understood. Opening ${destination.name.lowercase().replaceFirstChar { it.uppercase() }}."
            )
        } else {
            ControllerResult(
                understood = false,
                message = "I couldn't match that to a supported in-app command. Try: open chat, take me to AI Lab, or open settings."
            )
        }
    }

    private fun String.removePolitePrefix(): String {
        val prefixes = listOf("please ", "can you ", "could you ", "would you ")
        return prefixes.firstOrNull { startsWith(it) }?.let { removePrefix(it) } ?: this
    }

    private fun String.matchesAlias(vararg aliases: String): Boolean =
        aliases.any { this == it || endsWith(" $it") }
}
