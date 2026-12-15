package io.github.ahmadrahahleh91.permissionx

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionsResultTest {
    @Test
    fun `optional denial does not block the feature`() {
        val result =
            PermissionsResult(
                items =
                    listOf(
                        PermissionResult(Permission.Camera, PermissionStatus.Granted),
                        PermissionResult(
                            Permission.Notifications,
                            PermissionStatus.Denied(PermissionAction.OpenSettings),
                        ),
                    ),
                required = setOf(Permission.Camera.id),
                completed = true,
            )

        assertTrue(result.canContinue)
        assertEquals(1, result.deniedOptional.size)
        assertEquals(Permission.Notifications, result.settingsRequired.single().permission)
    }

    @Test
    fun `required denial blocks the feature`() {
        val result =
            PermissionsResult(
                items = listOf(PermissionResult(Permission.Camera, PermissionStatus.Denied())),
                required = setOf(Permission.Camera.id),
                completed = true,
            )

        assertFalse(result.canContinue)
        assertEquals(Permission.Camera, result.deniedRequired.single().permission)
    }
}
