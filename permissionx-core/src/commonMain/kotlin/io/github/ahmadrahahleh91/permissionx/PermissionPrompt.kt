package io.github.ahmadrahahleh91.permissionx

/**
 * UI decision produced by the request state and rendered by the application or Material3 module.
 */
public sealed interface PermissionPrompt {
    public val permissions: List<Permission>

    /** Explain why these permissions are needed before Android is asked for the first time. */
    public data class RationaleBeforeRequest(override val permissions: List<Permission>) :
        PermissionPrompt

    /** Explain why these permissions are needed before launching the runtime dialog. */
    public data class Rationale(override val permissions: List<Permission>) : PermissionPrompt

    /** Android is not expected to show another runtime dialog, or this is Settings-gated access. */
    public data class SettingsRequired(override val permissions: List<Permission>) :
        PermissionPrompt
}
