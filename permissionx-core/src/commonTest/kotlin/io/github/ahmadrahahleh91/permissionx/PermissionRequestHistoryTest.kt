package io.github.ahmadrahahleh91.permissionx

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionRequestHistoryTest {
    @Test
    fun `in-memory history tracks attempts by semantic requirement identity`() {
        val history = InMemoryPermissionRequestHistory()

        assertFalse(history.hasRequested(Permission.Camera))
        history.markRequested(Permission.Camera)

        assertTrue(history.hasRequested(Permission.Camera))
        assertFalse(history.hasRequested(Permission.Microphone))
    }
}
