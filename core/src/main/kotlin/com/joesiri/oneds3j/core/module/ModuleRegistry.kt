package com.joesiri.oneds3j.core.module

/**
 * In-memory registry with unique IDs and explicit lifecycle operations.
 */
class ModuleRegistry {
    private val modules = linkedMapOf<String, AiModule>()

    @Synchronized
    fun register(module: AiModule) {
        require(module.id.isNotBlank()) { "Module ID must not be blank." }
        require(module.description.isNotBlank()) { "Module description must not be blank." }
        check(!modules.containsKey(module.id)) { "Module already registered: ${module.id}" }
        module.initialize()
        modules[module.id] = module
    }

    @Synchronized
    fun find(id: String): AiModule? = modules[id]

    @Synchronized
    fun all(): List<AiModule> = modules.values.toList()

    @Synchronized
    fun unregister(id: String): Boolean {
        val module = modules.remove(id) ?: return false
        module.shutdown()
        return true
    }

    @Synchronized
    fun shutdownAll() {
        val snapshot = modules.values.toList().asReversed()
        modules.clear()
        snapshot.forEach { it.shutdown() }
    }
}
