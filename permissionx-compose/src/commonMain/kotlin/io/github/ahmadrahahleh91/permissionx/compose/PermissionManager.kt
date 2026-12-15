package io.github.ahmadrahahleh91.permissionx.compose
import io.github.ahmadrahahleh91.permissionx.*
public expect class PermissionManager : PermissionPromptState {
    override val pendingPrompt: PermissionPrompt?
    public fun status(permission: Permission): PermissionStatus
    public fun refresh(permission: Permission): PermissionStatus
    public fun request(required: Set<Permission>, optional: Set<Permission> = emptySet(), onResult: (PermissionsResult) -> Unit = {})
    public fun request(required: Set<Permission>, optional: Set<Permission> = emptySet(), showRationaleBeforeRequest: Boolean, onResult: (PermissionsResult) -> Unit = {})
    internal fun request(ownerKey: String, required: Set<Permission>, optional: Set<Permission> = emptySet(), showRationaleBeforeRequest: Boolean = false, onResult: (PermissionsResult) -> Unit = {})
    override fun confirmPrompt()
    internal fun confirmPrompt(ownerKey: String)
    override fun dismissPrompt()
    internal fun dismissPrompt(ownerKey: String)
    override fun openSettings(permission: Permission): Boolean
    internal fun openSettings(ownerKey: String, permission: Permission): Boolean
    internal fun prompt(ownerKey: String): PermissionPrompt?
    internal fun result(ownerKey: String): PermissionsResult?
    public companion object {
        public fun preview(statuses: Map<PermissionId, PermissionStatus>, rationalePermissions: Set<PermissionId> = emptySet()): PermissionManager
    }
}
