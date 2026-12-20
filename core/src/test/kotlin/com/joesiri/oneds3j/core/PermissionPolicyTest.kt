package com.joesiri.oneds3j.core

import com.joesiri.oneds3j.core.security.Permission
import com.joesiri.oneds3j.core.security.PermissionPolicy
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionPolicyTest {
    @Test
    fun permissionsAreDeniedByDefaultAndCanBeRevoked() {
        val policy = PermissionPolicy()
        assertFalse(policy.isGranted(Permission.READ_MEMORY))
        policy.grant(Permission.READ_MEMORY)
        assertTrue(policy.isGranted(Permission.READ_MEMORY))
        policy.revoke(Permission.READ_MEMORY)
        assertFalse(policy.isGranted(Permission.READ_MEMORY))
    }
}
