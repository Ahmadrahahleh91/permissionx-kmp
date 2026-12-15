package io.github.ahmadrahahleh91.permissionx.compose

import androidx.compose.runtime.Stable
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionAction
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt
import io.github.ahmadrahahleh91.permissionx.PermissionResult
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.PermissionsResult
import io.github.ahmadrahahleh91.permissionx.isSatisfied

/** State that drives either the built-in Material prompt or an application-owned renderer. */

/** Compose state for one permission. */
@Stable
public class PermissionState
internal constructor(
    private val manager: PermissionManager,
    private val ownerKey: String,
    public val permission: Permission,
) : PermissionPromptState {
    /** Whether [request] shows education before every requestable runtime batch. */
    public var showRationaleBeforeRequest: Boolean = false

    public val status: PermissionStatus
        get() = manager.status(permission)

    /** True only when the system has granted this permission. */
    public val isGranted: Boolean
        get() = status === PermissionStatus.Granted

    /** True when the feature needs no further permission action. */
    public val canUse: Boolean
        get() = status.isSatisfied

    /** True when the system granted a narrower form of access. */
    public val isLimited: Boolean
        get() = status is PermissionStatus.Limited

    /** True when the next available action is to ask the system for the permission. */
    public val needsRequest: Boolean
        get() = status.nextActionOrNull() == PermissionAction.Request

    /** True when the next available action is to open system Settings. */
    public val needsSettings: Boolean
        get() = status.nextActionOrNull() == PermissionAction.OpenSettings

    public val lastResult: PermissionResult?
        get() = manager.result(ownerKey)?.get(permission)

    override val pendingPrompt: PermissionPrompt?
        get() = manager.prompt(ownerKey)

    public fun refresh(): PermissionStatus = manager.refresh(permission)

    public fun request(onResult: (PermissionResult) -> Unit = {}) {
        request(
            showRationaleBeforeRequest = showRationaleBeforeRequest,
            onResult = onResult,
        )
    }

    /** Opt in to a [PermissionPrompt.Rationale] before each runtime batch, even the first ask. */
    public fun request(
        showRationaleBeforeRequest: Boolean,
        onResult: (PermissionResult) -> Unit = {},
    ) {
        manager.request(
            ownerKey,
            required = setOf(permission),
            showRationaleBeforeRequest = showRationaleBeforeRequest,
        ) { result ->
            result[permission]?.let(onResult)
        }
    }

    override fun confirmPrompt() {
        manager.confirmPrompt(ownerKey)
    }

    override fun dismissPrompt() {
        manager.dismissPrompt(ownerKey)
    }

    override fun openSettings(permission: Permission): Boolean =
        manager.openSettings(ownerKey, permission)
}

/** Compose state for required and optional permissions belonging to one feature. */
@Stable
public class PermissionsState
internal constructor(
    private val manager: PermissionManager,
    private val ownerKey: String,
    public val required: Set<Permission>,
    public val optional: Set<Permission>,
) : PermissionPromptState {
    /** Whether [request] shows education before every requestable runtime batch. */
    public var showRationaleBeforeRequest: Boolean = false

    public val statuses: Map<Permission, PermissionStatus>
        get() = (required + optional).associateWith(manager::status)

    /** True only when the system has granted every required permission. */
    public val areRequiredGranted: Boolean
        get() = required.all { status(it) === PermissionStatus.Granted }

    /** True when every required permission needs no further permission action. */
    public val canContinue: Boolean
        get() = required.all { status(it).isSatisfied }

    /** Required permissions whose current state prevents continuing. */
    public val deniedRequired: Set<Permission>
        get() = required.filterTo(linkedSetOf()) { !status(it).isSatisfied }

    /** Optional permissions whose current state prevents using their optional capability. */
    public val deniedOptional: Set<Permission>
        get() = optional.filterTo(linkedSetOf()) { !status(it).isSatisfied }

    /** Permissions whose current recovery action is to open system Settings. */
    public val settingsRequired: Set<Permission>
        get() =
            (required + optional).filterTo(linkedSetOf()) {
                status(it).nextActionOrNull() == PermissionAction.OpenSettings
            }

    public val lastResult: PermissionsResult?
        get() = manager.result(ownerKey)

    override val pendingPrompt: PermissionPrompt?
        get() = manager.prompt(ownerKey)

    public fun status(permission: Permission): PermissionStatus = manager.status(permission)

    public fun refresh() {
        (required + optional).forEach(manager::refresh)
    }

    public fun request(onResult: (PermissionsResult) -> Unit = {}) {
        request(
            showRationaleBeforeRequest = showRationaleBeforeRequest,
            onResult = onResult,
        )
    }

    /** Opt in to a [PermissionPrompt.Rationale] before each runtime batch, even the first ask. */
    public fun request(
        showRationaleBeforeRequest: Boolean,
        onResult: (PermissionsResult) -> Unit = {},
    ) {
        manager.request(ownerKey, required, optional, showRationaleBeforeRequest, onResult)
    }

    override fun confirmPrompt() {
        manager.confirmPrompt(ownerKey)
    }

    override fun dismissPrompt() {
        manager.dismissPrompt(ownerKey)
    }

    override fun openSettings(permission: Permission): Boolean =
        manager.openSettings(ownerKey, permission)
}

private fun PermissionStatus.nextActionOrNull(): PermissionAction? =
    when (this) {
        is PermissionStatus.Denied -> nextAction
        is PermissionStatus.Limited -> nextAction
        PermissionStatus.Granted,
        PermissionStatus.NotRequired,
        is PermissionStatus.Unavailable,
        is PermissionStatus.Misconfigured -> null
    }
