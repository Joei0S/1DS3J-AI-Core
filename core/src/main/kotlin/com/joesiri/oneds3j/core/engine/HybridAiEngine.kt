package com.joesiri.oneds3j.core.engine

enum class AiMode {
    /** Prefer the online provider; use the on-device provider when online is unavailable. */
    HYBRID,
    /** Never send the request to the online provider. */
    OFFLINE_ONLY,
    /** Prefer online; optionally fall back to the on-device provider. */
    ONLINE_ONLY
}

/**
 * Routes requests between online and on-device providers.
 *
 * The core only defines routing. A real local model runtime and a real remote
 * API adapter must be supplied by the Android/app layer before AI generation works.
 */
class HybridAiEngine(
    private val offlineProvider: LanguageModelProvider,
    private val onlineProvider: LanguageModelProvider,
    private val allowOfflineFallback: Boolean = true
) {
    fun generate(request: ModelRequest, mode: AiMode = AiMode.HYBRID): ModelResponse {
        val primary = when (mode) {
            AiMode.OFFLINE_ONLY -> offlineProvider
            AiMode.HYBRID, AiMode.ONLINE_ONLY -> onlineProvider
        }

        val fallback = when (mode) {
            AiMode.OFFLINE_ONLY -> null
            AiMode.HYBRID, AiMode.ONLINE_ONLY ->
                if (allowOfflineFallback) offlineProvider else null
        }

        if (primary.isAvailable()) {
            return ModelResponse(
                text = primary.generate(request),
                providerId = primary.id,
                usedFallback = false
            )
        }

        if (fallback != null && fallback.isAvailable()) {
            return ModelResponse(
                text = fallback.generate(request),
                providerId = fallback.id,
                usedFallback = true
            )
        }

        throw ModelUnavailableException(
            when (mode) {
                AiMode.OFFLINE_ONLY -> "The on-device model is not installed or ready."
                AiMode.HYBRID, AiMode.ONLINE_ONLY ->
                    "No model provider is available. Connect an online provider or install an on-device model."
            }
        )
    }
}
