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
 * A small, deterministic command interpreter for safe, in-app navigation.
 * It does not access Android settings, other apps, microphone, or device controls.
 */
class ControllerCommandInterpreter {
    fun interpret(command: String): ControllerResult {
        val normalized = command.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .removePrefix("please ")

        val destination = when (normalized) {
            "home", "open home", "go home", "go to home", "show home" -> AppDestination.HOME
            "chat", "open chat", "go to chat", "show chat", "start chat" -> AppDestination.CHAT
            "control", "open control", "go to control", "show control", "control center", "open control center" -> AppDestination.CONTROL
            "lab", "open lab", "open ai lab", "go to lab", "go to ai lab", "show ai lab" -> AppDestination.LAB
            "settings", "open settings", "go to settings", "show settings" -> AppDestination.SETTINGS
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
                message = "I couldn't match that to a supported in-app command. Try: open chat, open home, or open settings."
            )
        }
    }
}
