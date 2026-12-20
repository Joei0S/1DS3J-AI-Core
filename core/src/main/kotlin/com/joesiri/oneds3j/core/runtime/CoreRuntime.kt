package com.joesiri.oneds3j.core.runtime

import com.joesiri.oneds3j.core.engine.KnowledgeEngine
import com.joesiri.oneds3j.core.engine.MemoryEngine
import com.joesiri.oneds3j.core.engine.PersonalityEngine
import com.joesiri.oneds3j.core.module.ModuleRegistry
import com.joesiri.oneds3j.core.security.Permission
import com.joesiri.oneds3j.core.security.PermissionDeniedException
import com.joesiri.oneds3j.core.security.PermissionPolicy

/**
 * Android-independent composition root for 1DS3J.
 * It intentionally does not access files, network, microphone, or device APIs.
 */
class CoreRuntime(
    val modules: ModuleRegistry = ModuleRegistry(),
    val permissions: PermissionPolicy = PermissionPolicy(),
    val memory: MemoryEngine? = null,
    val personality: PersonalityEngine? = null,
    val knowledge: KnowledgeEngine? = null
) {
    fun requirePermission(permission: Permission) {
        if (!permissions.isGranted(permission)) {
            throw PermissionDeniedException(permission)
        }
    }

    fun remember(message: com.joesiri.oneds3j.core.model.AssistantMessage) {
        requirePermission(Permission.WRITE_MEMORY)
        checkNotNull(memory) { "Memory engine is not configured." }.remember(message)
    }

    fun recentMemory(limit: Int) =
        run {
            require(limit >= 0) { "Limit cannot be negative." }
            requirePermission(Permission.READ_MEMORY)
            checkNotNull(memory) { "Memory engine is not configured." }.recent(limit)
        }

    fun shutdown() {
        modules.shutdownAll()
    }
}
