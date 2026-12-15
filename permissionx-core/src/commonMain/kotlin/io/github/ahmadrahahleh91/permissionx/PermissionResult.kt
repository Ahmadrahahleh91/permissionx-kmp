package io.github.ahmadrahahleh91.permissionx

/** Fresh state for one permission after a check or request. */
public data class PermissionResult(
    public val permission: Permission,
    public val status: PermissionStatus,
    /** A prerequisite that prevented this permission from being requested in this operation. */
    public val blockedBy: Permission? = null,
)

/** Structured result for one single- or multi-permission feature request. */
public data class PermissionsResult(
    public val items: List<PermissionResult>,
    public val required: Set<PermissionId>,
    public val completed: Boolean,
) {
    /** Required permissions are all satisfied. Optional denial does not change this value. */
    public val canContinue: Boolean = required.all { id ->
        items.firstOrNull { it.permission.id == id }?.status?.isSatisfied == true
    }

    public val deniedRequired: List<PermissionResult> = items.filter {
        it.permission.id in required && !it.status.isSatisfied
    }

    public val deniedOptional: List<PermissionResult> = items.filter {
        it.permission.id !in required && !it.status.isSatisfied
    }

    public val settingsRequired: List<PermissionResult> = items.filter {
        it.blockedBy == null &&
            ((it.status as? PermissionStatus.Denied)?.nextAction == PermissionAction.OpenSettings ||
                (it.status as? PermissionStatus.Limited)?.nextAction ==
                    PermissionAction.OpenSettings)
    }

    public operator fun get(permission: Permission): PermissionResult? = items.firstOrNull {
        it.permission.id == permission.id
    }
}
