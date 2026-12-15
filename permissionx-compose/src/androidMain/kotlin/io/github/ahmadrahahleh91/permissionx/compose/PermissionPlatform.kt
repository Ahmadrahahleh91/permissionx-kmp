package io.github.ahmadrahahleh91.permissionx.compose

import android.app.Activity
import io.github.ahmadrahahleh91.permissionx.ConfigurationIssue
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionAction
import io.github.ahmadrahahleh91.permissionx.PermissionId
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.android.AndroidPermissionChecker
import io.github.ahmadrahahleh91.permissionx.android.AndroidPermissionResolution
import io.github.ahmadrahahleh91.permissionx.android.PermissionSettingsNavigator

internal interface PermissionPlatform {
    fun check(permission: Permission): PermissionStatus

    fun resolution(permission: Permission): AndroidPermissionResolution

    fun manifestIssues(permission: Permission): List<ConfigurationIssue>

    fun runtimePermissions(permission: Permission): List<String>

    fun markRequestStarted(permission: Permission)

    fun openSettings(permission: Permission): Boolean
}

internal class AndroidPermissionPlatform(
    private val checker: AndroidPermissionChecker,
    private val navigator: PermissionSettingsNavigator,
    private val activity: Activity?,
) : PermissionPlatform {
    override fun check(permission: Permission): PermissionStatus =
        checker.check(permission, activity)

    override fun resolution(permission: Permission): AndroidPermissionResolution =
        checker.resolution(permission)

    override fun manifestIssues(permission: Permission): List<ConfigurationIssue> =
        checker.manifestIssues(permission)

    override fun runtimePermissions(permission: Permission): List<String> =
        checker.runtimePermissions(permission)

    override fun markRequestStarted(permission: Permission) {
        checker.markRequestStarted(permission)
    }

    override fun openSettings(permission: Permission): Boolean = navigator.open(permission)
}

internal class PreviewPermissionPlatform(
    private val statuses: Map<PermissionId, PermissionStatus>,
    private val rationalePermissions: Set<PermissionId>,
) : PermissionPlatform {
    override fun check(permission: Permission): PermissionStatus =
        statuses[permission.id]
            ?: if (permission.id in rationalePermissions) {
                PermissionStatus.Denied(PermissionAction.ShowRationale)
            } else {
                PermissionStatus.Denied(PermissionAction.Request)
            }

    override fun resolution(permission: Permission): AndroidPermissionResolution =
        AndroidPermissionResolution.Runtime(listOf(permission.id.value))

    override fun manifestIssues(permission: Permission): List<ConfigurationIssue> = emptyList()

    override fun runtimePermissions(permission: Permission): List<String> =
        listOf(permission.id.value)

    override fun markRequestStarted(permission: Permission) = Unit

    override fun openSettings(permission: Permission): Boolean = false
}
