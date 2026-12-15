package io.github.ahmadrahahleh91.permissionx.compose

import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt

public interface PermissionPromptState {
    public val pendingPrompt: PermissionPrompt?

    public fun confirmPrompt()

    public fun dismissPrompt()

    public fun openSettings(permission: Permission): Boolean
}
