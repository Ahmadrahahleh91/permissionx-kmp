package io.github.ahmadrahahleh91.permissionx.material3

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import io.github.ahmadrahahleh91.permissionx.material3.resources.*
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt as PromptModel
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptState

/**
 * Renders the current permission prompt. State changes show and dismiss the dialog automatically;
 * application content does not need to be wrapped in a host.
 */
@Composable
public fun PermissionPrompt(
    state: PermissionPromptState,
    rationaleTitle: String? = null,
    rationaleDescription: String? = null,
    settingsTitle: String? = null,
    settingsDescription: String? = null,
    permissionLabel: (Permission) -> String = Permission::defaultLabel,
) {
    val prompt = state.pendingPrompt ?: return
    val permissionNames =
        prompt.permissions.joinToString(separator = ", ", transform = permissionLabel)
    when (prompt) {
        is PromptModel.RationaleBeforeRequest,
        is PromptModel.Rationale ->
            AlertDialog(
                onDismissRequest = state::dismissPrompt,
                title = {
                    Text(rationaleTitle ?: stringResource(Res.string.permissionx_rationale_title))
                },
                text = {
                    Text(
                        rationaleDescription
                            ?: stringResource(
                                Res.string.permissionx_rationale_description,
                                permissionNames,
                            )
                    )
                },
                confirmButton = {
                    TextButton(onClick = state::confirmPrompt) {
                        Text(stringResource(Res.string.permissionx_action_continue))
                    }
                },
                dismissButton = {
                    TextButton(onClick = state::dismissPrompt) {
                        Text(stringResource(Res.string.permissionx_action_not_now))
                    }
                },
            )
        is PromptModel.SettingsRequired ->
            AlertDialog(
                onDismissRequest = state::dismissPrompt,
                title = {
                    Text(settingsTitle ?: stringResource(Res.string.permissionx_settings_title))
                },
                text = {
                    Text(
                        settingsDescription
                            ?: stringResource(
                                Res.string.permissionx_settings_description,
                                permissionNames,
                            )
                    )
                },
                confirmButton = {
                    TextButton(onClick = state::confirmPrompt) {
                        Text(stringResource(Res.string.permissionx_action_open_settings))
                    }
                },
                dismissButton = {
                    TextButton(onClick = state::dismissPrompt) {
                        Text(stringResource(Res.string.permissionx_action_not_now))
                    }
                },
            )
    }
}

private fun Permission.defaultLabel(): String =
    when (this) {
        Permission.Camera -> "Camera"
        Permission.Microphone -> "Microphone"
        Permission.Notifications -> "Notifications"
        is Permission.Location -> if (background) "Background location" else "Location"
        is Permission.VisualMedia -> "Photos and videos"
        Permission.AudioMedia -> "Audio files"
        Permission.Contacts -> "Contacts"
        Permission.WriteContacts -> "Edit contacts"
        Permission.Calendar -> "Calendar"
        Permission.ActivityRecognition -> "Physical activity"
        Permission.Bluetooth.Scan -> "Bluetooth scanning"
        Permission.Bluetooth.Connect -> "Bluetooth connection"
        Permission.Bluetooth.Advertise -> "Bluetooth advertising"
        Permission.NearbyWifi -> "Nearby Wi-Fi"
        Permission.LocalNetwork -> "Local network"
        Permission.ReadPhoneState -> "Phone state"
        Permission.ReadPhoneNumbers -> "Phone number"
        Permission.CallPhone -> "Phone calls"
        Permission.AnswerPhoneCalls -> "Answer phone calls"
        Permission.ReadCallLog -> "Call log"
        Permission.WriteCallLog -> "Edit call log"
        Permission.ReadSms -> "SMS messages"
        Permission.ReceiveSms -> "Receive SMS"
        Permission.SendSms -> "Send SMS"
        Permission.BodySensors -> "Body sensors"
        Permission.Special.DrawOverOtherApps -> "Display over other apps"
        Permission.Special.ModifySystemSettings -> "Modify system settings"
        Permission.Special.ExactAlarms -> "Exact alarms"
        Permission.Special.ManageAllFiles -> "All files"
        Permission.Special.InstallUnknownApps -> "Install unknown apps"
        Permission.Special.NotificationPolicy -> "Do Not Disturb"
        Permission.Special.UsageAccess -> "Usage access"
        Permission.Special.NotificationListener -> "Notification listener"
        Permission.Special.FullScreenIntent -> "Full-screen notifications"
        Permission.Special.IgnoreBatteryOptimizations -> "Battery optimization exemption"
        is Permission.Runtime -> manifestPermission.substringAfterLast('.')
        is Permission.ManifestOnly -> manifestPermission.substringAfterLast('.')
        is Permission.Privileged -> id.value
    }
