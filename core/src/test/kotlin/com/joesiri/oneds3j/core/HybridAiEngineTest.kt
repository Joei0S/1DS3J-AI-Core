package com.joesiri.oneds3j.core

import com.joesiri.oneds3j.core.engine.AiMode
import com.joesiri.oneds3j.core.engine.HybridAiEngine
import com.joesiri.oneds3j.core.engine.LanguageModelProvider
import com.joesiri.oneds3j.core.engine.ModelRequest
import com.joesiri.oneds3j.core.engine.ModelUnavailableException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HybridAiEngineTest {
    private class FakeProvider(
        override val id: String,
        private val available: Boolean,
        private val answer: String
    ) : LanguageModelProvider {
        var calls = 0
        override fun isAvailable() = available
        override fun generate(request: ModelRequest): String {
            calls++
            return answer
        }
    }

    @Test
    fun hybridPrefersOnlineWhenAvailable() {
        val offline = FakeProvider("device", true, "local answer")
        val online = FakeProvider("cloud", true, "cloud answer")

        val result = HybridAiEngine(offline, online).generate(ModelRequest("Hello"))

        assertEquals("cloud answer", result.text)
        assertEquals("cloud", result.providerId)
        assertFalse(result.usedFallback)
        assertEquals(0, offline.calls)
        assertEquals(1, online.calls)
    }

    @Test
    fun hybridFallsBackToOfflineWhenOnlineUnavailable() {
        val offline = FakeProvider("device", true, "local answer")
        val online = FakeProvider("cloud", false, "cloud answer")

        val result = HybridAiEngine(offline, online).generate(ModelRequest("Hello"))

        assertEquals("device", result.providerId)
        assertTrue(result.usedFallback)
        assertEquals(1, offline.calls)
    }

    @Test
    fun offlineOnlyNeverCallsOnlineProvider() {
        val offline = FakeProvider("device", true, "local answer")
        val online = FakeProvider("cloud", true, "cloud answer")

        val result = HybridAiEngine(offline, online).generate(
            ModelRequest("Private question"),
            AiMode.OFFLINE_ONLY
        )

        assertEquals("device", result.providerId)
        assertEquals(0, online.calls)
    }

    @Test
    fun unavailableProvidersProduceClearError() {
        val offline = FakeProvider("device", false, "local answer")
        val online = FakeProvider("cloud", false, "cloud answer")

        assertFailsWith<ModelUnavailableException> {
            HybridAiEngine(offline, online).generate(ModelRequest("Hello"))
        }
    }

    @Test
    fun onlineOnlyCanDisableOfflineFallback() {
        val offline = FakeProvider("device", true, "local answer")
        val online = FakeProvider("cloud", false, "cloud answer")

        assertFailsWith<ModelUnavailableException> {
            HybridAiEngine(offline, online, allowOfflineFallback = false)
                .generate(ModelRequest("Hello"), AiMode.ONLINE_ONLY)
        }
        assertEquals(0, offline.calls)
    }
}
