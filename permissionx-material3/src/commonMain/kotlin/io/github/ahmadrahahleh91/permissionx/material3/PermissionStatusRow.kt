package io.github.ahmadrahahleh91.permissionx.material3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import io.github.ahmadrahahleh91.permissionx.material3.resources.*
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.ahmadrahahleh91.permissionx.PermissionAction
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.compose.PermissionState

/**
 * A small optional Material3 status/action row.
 *
 * Applications retain ownership of purpose text and may replace this component entirely.
 */
@Composable
public fun PermissionStatusRow(
    state: PermissionState,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    requestLabel: String? = null,
    settingsLabel: String? = null,
) {
    val statusText = state.status.toStatusText()
    val resolvedRequestLabel = requestLabel ?: stringResource(Res.string.permissionx_action_allow)
    val resolvedSettingsLabel =
        settingsLabel ?: stringResource(Res.string.permissionx_action_open_settings)
    Column(
        modifier =
            modifier.fillMaxWidth().semantics { stateDescription = statusText }.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(description, style = MaterialTheme.typography.bodyMedium)
        Text(statusText, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (state.status) {
                PermissionStatus.Granted,
                PermissionStatus.NotRequired -> Unit
                is PermissionStatus.Denied ->
                    when ((state.status as PermissionStatus.Denied).nextAction) {
                        PermissionAction.Request,
                        PermissionAction.ShowRationale ->
                            Button(onClick = state::request) { Text(resolvedRequestLabel) }
                        PermissionAction.OpenSettings ->
                            OutlinedButton(onClick = state::request) {
                                Text(resolvedSettingsLabel)
                            }
                        PermissionAction.None -> Unit
                    }
                is PermissionStatus.Limited -> {
                    Button(onClick = state::request) {
                        Text(stringResource(Res.string.permissionx_action_manage_access))
                    }
                }
                is PermissionStatus.Misconfigured,
                is PermissionStatus.Unavailable -> Unit
            }
        }
    }
}

@Composable
private fun PermissionStatus.toStatusText(): String =
    when (this) {
        PermissionStatus.Granted -> stringResource(Res.string.permissionx_status_allowed)
        PermissionStatus.NotRequired -> stringResource(Res.string.permissionx_status_not_required)
        is PermissionStatus.Denied -> stringResource(Res.string.permissionx_status_denied)
        is PermissionStatus.Limited -> stringResource(Res.string.permissionx_status_limited)
        is PermissionStatus.Misconfigured ->
            stringResource(Res.string.permissionx_status_misconfigured)
        is PermissionStatus.Unavailable -> stringResource(Res.string.permissionx_status_unavailable)
    }
