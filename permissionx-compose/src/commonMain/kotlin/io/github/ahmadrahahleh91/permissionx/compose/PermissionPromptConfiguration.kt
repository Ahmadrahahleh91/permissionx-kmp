package io.github.ahmadrahahleh91.permissionx.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt

/** Configures prompt UI rendered automatically by the Material3 remember functions. */
@Stable
public class PermissionPromptConfiguration(
    /** Shows education before every requestable runtime batch, including the first request. */
    public val showRationaleBeforeRequest: Boolean = false,
    public val rationaleBeforeTitle: String? = null,
    public val rationaleBeforeDescription: String? = null,
    /** Replaces the complete pre-request UI, including its container and controls. */
    public val rationaleBeforeContent: (@Composable PermissionPromptScope.() -> Unit)? = null,
    public val rationaleTitle: String? = null,
    public val rationaleDescription: String? = null,
    /** Replaces the complete retry-rationale UI, including its container and controls. */
    public val rationaleContent: (@Composable PermissionPromptScope.() -> Unit)? = null,
    public val settingsTitle: String? = null,
    public val settingsDescription: String? = null,
    /** Replaces the complete Settings-recovery UI, including its container and controls. */
    public val settingsContent: (@Composable PermissionPromptScope.() -> Unit)? = null,
)

/** Information and actions for a custom permission prompt UI. */
@Stable
public class PermissionPromptScope
public constructor(
    public val prompt: PermissionPrompt,
    private val state: PermissionPromptState,
) {
    /** Continues with the native request or opens the relevant Settings destination. */
    public fun confirm(): Unit = state.confirmPrompt()

    /** Dismisses the current prompt and cancels its active request. */
    public fun dismiss(): Unit = state.dismissPrompt()
}
