package com.joesiri.oneds3j.core.module

/**
 * A capability that can be registered with the runtime.
 * Modules must not perform work until explicitly invoked by the host.
 */
interface AiModule {
    val id: String
    val description: String

    fun initialize()
    fun shutdown()
}
