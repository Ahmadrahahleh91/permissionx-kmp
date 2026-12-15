@file:JvmName("RememberPermissionStateKt")
@file:JvmMultifileClass
@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)
package io.github.ahmadrahahleh91.permissionx.compose
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.ahmadrahahleh91.permissionx.Permission
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@Composable
public expect fun rememberPermissionManager(): PermissionManager

@Composable
public fun rememberPermissionState(permission: Permission): PermissionState =
    rememberPermissionState(permission, rememberPermissionManager())

@Composable
public fun rememberPermissionState(
    permission: Permission,
    manager: PermissionManager,
): PermissionState {
    val ownerKey = rememberSaveable(permission) { "permission:${kotlin.uuid.Uuid.random()}" }
    val state =
        remember(manager, ownerKey, permission) { PermissionState(manager, ownerKey, permission) }
    LaunchedEffect(state) { state.refresh() }
    return state
}

@Composable
public fun rememberPermissionsState(
    required: Set<Permission>,
    optional: Set<Permission> = emptySet(),
): PermissionsState = rememberPermissionsState(required, optional, rememberPermissionManager())

@Composable
public fun rememberPermissionsState(
    required: Set<Permission>,
    optional: Set<Permission> = emptySet(),
    manager: PermissionManager,
): PermissionsState {
    val ownerKey = rememberSaveable(required, optional) { "permissions:${kotlin.uuid.Uuid.random()}" }
    val state =
        remember(manager, ownerKey, required, optional) {
            PermissionsState(manager, ownerKey, required, optional)
        }
    LaunchedEffect(state) { state.refresh() }
    return state
}

