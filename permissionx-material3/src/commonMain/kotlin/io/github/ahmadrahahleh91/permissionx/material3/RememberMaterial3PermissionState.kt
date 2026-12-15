package io.github.ahmadrahahleh91.permissionx.material3

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import io.github.ahmadrahahleh91.permissionx.material3.resources.*
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt
import io.github.ahmadrahahleh91.permissionx.compose.PermissionManager
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptConfiguration
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptScope
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptState
import io.github.ahmadrahahleh91.permissionx.compose.PermissionState
import io.github.ahmadrahahleh91.permissionx.compose.PermissionsState
import io.github.ahmadrahahleh91.permissionx.compose.rememberPermissionManager
import io.github.ahmadrahahleh91.permissionx.compose.rememberPermissionState as rememberComposePermissionState
import io.github.ahmadrahahleh91.permissionx.compose.rememberPermissionsState as rememberComposePermissionsState

/** Returns state and renders Material3 prompt UI configured by [promptConfiguration]. */
@Composable
public fun rememberPermissionState(
    permission: Permission,
    promptConfiguration: PermissionPromptConfiguration,
): PermissionState =
    rememberPermissionState(permission, rememberPermissionManager(), promptConfiguration)

/** Returns state with an explicit manager and renders Material3 prompt UI. */
@Composable
public fun rememberPermissionState(
    permission: Permission,
    manager: PermissionManager,
    promptConfiguration: PermissionPromptConfiguration,
): PermissionState {
    val state = rememberComposePermissionState(permission, manager)
    SideEffect { state.showRationaleBeforeRequest = promptConfiguration.showRationaleBeforeRequest }
    Material3AutomaticPermissionPrompt(state, promptConfiguration)
    return state
}

/** Returns grouped state and renders Material3 prompt UI configured by [promptConfiguration]. */
@Composable
public fun rememberPermissionsState(
    required: Set<Permission>,
    promptConfiguration: PermissionPromptConfiguration,
    optional: Set<Permission> = emptySet(),
): PermissionsState =
    rememberPermissionsState(required, optional, rememberPermissionManager(), promptConfiguration)

/** Returns grouped state with an explicit manager and renders Material3 prompt UI. */
@Composable
public fun rememberPermissionsState(
    required: Set<Permission>,
    optional: Set<Permission>,
    manager: PermissionManager,
    promptConfiguration: PermissionPromptConfiguration,
): PermissionsState {
    val state = rememberComposePermissionsState(required, optional, manager)
    SideEffect { state.showRationaleBeforeRequest = promptConfiguration.showRationaleBeforeRequest }
    Material3AutomaticPermissionPrompt(state, promptConfiguration)
    return state
}

@Composable
private fun Material3AutomaticPermissionPrompt(
    state: PermissionPromptState,
    configuration: PermissionPromptConfiguration,
) {
    val prompt = state.pendingPrompt ?: return
    val scope = remember(prompt, state) { PermissionPromptScope(prompt, state) }
    when (prompt) {
        is PermissionPrompt.RationaleBeforeRequest ->
            configuration.rationaleBeforeContent?.let { with(scope) { it() } }
                ?: Material3Prompt(
                    scope = scope,
                    title =
                        configuration.rationaleBeforeTitle
                            ?: stringResource(Res.string.permissionx_rationale_title),
                    description =
                        configuration.rationaleBeforeDescription
                            ?: stringResource(
                                Res.string.permissionx_rationale_before_description,
                                prompt.permissions.names(),
                            ),
                    confirmLabel = stringResource(Res.string.permissionx_action_continue),
                )
        is PermissionPrompt.Rationale ->
            configuration.rationaleContent?.let { with(scope) { it() } }
                ?: Material3Prompt(
                    scope = scope,
                    title =
                        configuration.rationaleTitle
                            ?: stringResource(Res.string.permissionx_rationale_title),
                    description =
                        configuration.rationaleDescription
                            ?: stringResource(
                                Res.string.permissionx_rationale_description,
                                prompt.permissions.names(),
                            ),
                    confirmLabel = stringResource(Res.string.permissionx_action_continue),
                )
        is PermissionPrompt.SettingsRequired ->
            configuration.settingsContent?.let { with(scope) { it() } }
                ?: Material3Prompt(
                    scope = scope,
                    title =
                        configuration.settingsTitle
                            ?: stringResource(Res.string.permissionx_settings_title),
                    description =
                        configuration.settingsDescription
                            ?: stringResource(
                                Res.string.permissionx_settings_description,
                                prompt.permissions.names(),
                            ),
                    confirmLabel = stringResource(Res.string.permissionx_action_open_settings),
                )
    }
}

@Composable
private fun Material3Prompt(
    scope: PermissionPromptScope,
    title: String,
    description: String,
    confirmLabel: String,
) {
    AlertDialog(
        onDismissRequest = scope::dismiss,
        title = { Text(title) },
        text = { Text(description) },
        confirmButton = {
            TextButton(onClick = scope::confirm) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = scope::dismiss) {
                Text(stringResource(Res.string.permissionx_action_not_now))
            }
        },
    )
}

private fun List<Permission>.names(): String = joinToString { it.id.value }
