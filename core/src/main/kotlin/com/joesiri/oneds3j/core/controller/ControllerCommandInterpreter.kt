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
 * A deterministic first-stage command interpreter for safe, in-app navigation.
 * It does not access Android settings, other apps, microphone, or device controls.
 */
class ControllerCommandInterpreter {
    fun interpret(command: String): ControllerResult {
        val normalized = command.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .removePrefix("please ")
            .removePrefix("can you ")
            .removePrefix("could you ")
            .removePrefix("would you ")

        val destination = when {
            normalized == "home" ||
                normalized.endsWith(" open home") ||
                normalized.endsWith(" go home") ||
                normalized.endsWith(" go to home") ||
                normalized.endsWith(" show home") ||
                normalized.endsWith(" take me home") -> AppDestination.HOME

            normalized == "chat" ||
                normalized.endsWith(" open chat") ||
                normalized.endsWith(" go to chat") ||
                normalized.endsWith(" show chat") ||
                normalized.endsWith(" start chat") ||
                normalized.endsWith(" take me to chat") ||
                normalized.endsWith(" switch to chat") ||
                normalized.endsWith(" navigate to chat") -> AppDestination.CHAT

            normalized == "control" ||
                normalized.endsWith(" open control") ||
                normalized.endsWith(" go to control") ||
                normalized.endsWith(" show control") ||
                normalized.endsWith(" control center") ||
                normalized.endsWith(" open control center") ||
                normalized.endsWith(" take me to control") -> AppDestination.CONTROL

            normalized == "lab" ||
                normalized.endsWith(" open lab") ||
                normalized.endsWith(" open ai lab") ||
                normalized.endsWith(" go to lab") ||
                normalized.endsWith(" go to ai lab") ||
                normalized.endsWith(" show ai lab") ||
                normalized.endsWith(" take me to ai lab") ||
                normalized.endsWith(" switch to ai lab") -> AppDestination.LAB

            normalized == "settings" ||
                normalized.endsWith(" open settings") ||
                normalized.endsWith(" go to settings") ||
                normalized.endsWith(" show settings") ||
                normalized.endsWith(" take me to settings") ||
                normalized.endsWith(" switch to settings") ||
                normalized.endsWith(" navigate to settings") -> AppDestination.SETTINGS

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
}
