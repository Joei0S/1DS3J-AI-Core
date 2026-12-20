package com.joesiri.oneds3j.core

import com.joesiri.oneds3j.core.module.AiModule
import com.joesiri.oneds3j.core.module.ModuleRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class ModuleRegistryTest {
    private class FakeModule(override val id: String) : AiModule {
        override val description = "Test module"
        var initialized = false
        var stopped = false
        override fun initialize() { initialized = true }
        override fun shutdown() { stopped = true }
    }

    @Test
    fun registerFindAndUnregisterRespectLifecycle() {
        val registry = ModuleRegistry()
        val module = FakeModule("sample")
        registry.register(module)

        assertTrue(module.initialized)
        assertEquals(module, registry.find("sample"))
        assertTrue(registry.unregister("sample"))
        assertTrue(module.stopped)
        assertNull(registry.find("sample"))
        assertFalse(registry.unregister("sample"))
    }

    @Test
    fun duplicateIdsAreRejected() {
        val registry = ModuleRegistry()
        registry.register(FakeModule("sample"))
        assertFailsWith<IllegalStateException> {
            registry.register(FakeModule("sample"))
        }
    }
}
