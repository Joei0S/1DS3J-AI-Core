package com.joesiri.oneds3j.core

import com.joesiri.oneds3j.core.controller.AppDestination
import com.joesiri.oneds3j.core.controller.ControllerCommandInterpreter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ControllerCommandInterpreterTest {
    private val interpreter = ControllerCommandInterpreter()

    @Test
    fun understandsChatNavigation() {
        val result = interpreter.interpret("Please open chat")
        assertTrue(result.understood)
        assertEquals(AppDestination.CHAT, result.destination)
    }

    @Test
    fun understandsSettingsWithDifferentCase() {
        val result = interpreter.interpret("OPEN SETTINGS")
        assertTrue(result.understood)
        assertEquals(AppDestination.SETTINGS, result.destination)
    }

    @Test
    fun understandsAiLabAlias() {
        val result = interpreter.interpret("go to ai lab")
        assertEquals(AppDestination.LAB, result.destination)
    }

    @Test
    fun rejectsUnsupportedDeviceCommand() {
        val result = interpreter.interpret("turn on microphone")
        assertFalse(result.understood)
        assertEquals(null, result.destination)
    }

    @Test
    fun rejectsBlankCommand() {
        assertFalse(interpreter.interpret("   ").understood)
    }

    @Test
    fun understandsConversationalNavigationToSettings() {
        val result = interpreter.interpret("Can you take me to settings?")
        assertTrue(result.understood)
        assertEquals(AppDestination.SETTINGS, result.destination)
    }

    @Test
    fun understandsSwitchToAiLab() {
        val result = interpreter.interpret("please switch to AI Lab")
        assertTrue(result.understood)
        assertEquals(AppDestination.LAB, result.destination)
    }
}
