package io.github.ahmadrahahleh91.permissionx.composetesting

import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionId
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.compose.PermissionManager

/** One deterministic permission status supplied to a preview or Compose UI test. */
public data class PreviewPermissionStatus(
    public val permission: Permission,
    public val status: PermissionStatus,
)

/** Creates a manager that never reads Android state or launches system UI. */
public fun previewPermissionManager(
    vararg statuses: PreviewPermissionStatus,
    rationalePermissions: Set<PermissionId> = emptySet(),
): PermissionManager =
    PermissionManager.preview(
        statuses.associate { status -> status.permission.id to status.status },
        rationalePermissions,
    )
