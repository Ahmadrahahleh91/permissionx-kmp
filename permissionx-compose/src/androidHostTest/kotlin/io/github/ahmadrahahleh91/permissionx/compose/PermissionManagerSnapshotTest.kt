package io.github.ahmadrahahleh91.permissionx.compose

import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionId
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

class PermissionManagerSnapshotTest {
    @Test
    fun `permission encoding preserves existing URL safe snapshots and unicode ids`() {
        val id = "custom|صلاحية/📷"
        val name = "android.permission.CAMERA"
        val permission = Permission.Runtime(PermissionId(id), name)
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val legacy =
            "runtime|${encoder.encodeToString(id.encodeToByteArray())}|${encoder.encodeToString(name.encodeToByteArray())}"

        assertEquals(legacy, encodePermission(permission))
        assertEquals(permission, decodePermission(legacy))
        assertEquals(Permission.Camera, decodePermission(encodePermission(Permission.Camera)))
    }
}
