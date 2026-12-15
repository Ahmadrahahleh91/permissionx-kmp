package io.github.ahmadrahahleh91.permissionx.compose

import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionAction
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class PermissionManagerPreviewTest {
    @Test
    fun `preview manager returns injected status without an Android host`() {
        val manager =
            PermissionManager.preview(mapOf(Permission.Camera.id to PermissionStatus.Granted))

        assertEquals(PermissionStatus.Granted, manager.refresh(Permission.Camera))
        assertEquals(
            PermissionStatus.Denied(PermissionAction.Request),
            manager.refresh(Permission.Microphone),
        )
    }

    @Test
    fun `preview manager exposes rationale as state`() {
        val manager =
            PermissionManager.preview(
                statuses =
                    mapOf(
                        Permission.Camera.id to
                            PermissionStatus.Denied(PermissionAction.ShowRationale)
                    )
            )

        manager.request(required = setOf(Permission.Camera))

        assertEquals(PermissionPrompt.Rationale(listOf(Permission.Camera)), manager.pendingPrompt)
    }
}
