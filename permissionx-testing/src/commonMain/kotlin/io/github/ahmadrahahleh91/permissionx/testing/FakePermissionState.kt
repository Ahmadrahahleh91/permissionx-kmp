package io.github.ahmadrahahleh91.permissionx.testing

import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionId
import io.github.ahmadrahahleh91.permissionx.PermissionResult
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.PermissionsResult

/** Deterministic in-memory permission state for feature tests. */
public class FakePermissionState {
    private val statuses: MutableMap<PermissionId, PermissionStatus> = mutableMapOf()

    public fun set(permission: Permission, status: PermissionStatus) {
        statuses[permission.id] = status
    }

    public fun status(permission: Permission): PermissionStatus =
        statuses[permission.id] ?: PermissionStatus.Denied()

    public fun result(
        required: Set<Permission>,
        optional: Set<Permission> = emptySet(),
        completed: Boolean = true,
    ): PermissionsResult =
        PermissionsResult(
            items =
                (required + optional).distinctBy(Permission::id).map {
                    PermissionResult(it, status(it))
                },
            required = required.mapTo(mutableSetOf(), Permission::id),
            completed = completed,
        )
}
