package com.joesiri.oneds3j.core.security

enum class Permission {
    READ_MEMORY,
    WRITE_MEMORY,
    USE_KNOWLEDGE,
    EXECUTE_MODULE
}

/**
 * Explicit allow-list. The core grants nothing by default.
 * A platform UI must obtain user consent before changing this policy.
 */
class PermissionPolicy(initiallyGranted: Set<Permission> = emptySet()) {
    private val granted = initiallyGranted.toMutableSet()

    @Synchronized
    fun isGranted(permission: Permission): Boolean = permission in granted

    @Synchronized
    fun grant(permission: Permission) {
        granted += permission
    }

    @Synchronized
    fun revoke(permission: Permission) {
        granted -= permission
    }

    @Synchronized
    fun snapshot(): Set<Permission> = granted.toSet()
}

class PermissionDeniedException(permission: Permission) :
    SecurityException("Permission not granted: $permission")
