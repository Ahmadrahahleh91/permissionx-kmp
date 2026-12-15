package io.github.ahmadrahahleh91.permissionx.testing

import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.PermissionsResult

/** Fails with a readable result when a feature's required access is not usable. */
public fun PermissionsResult.assertCanContinue(): PermissionsResult {
    check(canContinue) { "Expected permission request to continue, but was $items." }
    return this
}

/** Fails unless this status is a denial. */
public fun PermissionStatus.assertDenied(): PermissionStatus.Denied {
    check(this is PermissionStatus.Denied) { "Expected denied permission, but was $this." }
    return this
}
