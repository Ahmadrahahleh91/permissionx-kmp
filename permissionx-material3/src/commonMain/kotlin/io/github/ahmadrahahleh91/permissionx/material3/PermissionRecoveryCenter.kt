package io.github.ahmadrahahleh91.permissionx.material3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import io.github.ahmadrahahleh91.permissionx.material3.resources.*
import androidx.compose.ui.unit.dp
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionStatus

/** Application-owned content rendered by [PermissionRecoveryCenter]. */
public data class PermissionRecoveryItem(
    public val permission: Permission,
    public val title: String,
    public val description: String,
    public val status: PermissionStatus,
    public val canOpenSettings: Boolean,
)

/** A deliberate recovery action selected by the user. */
public sealed interface PermissionRecoveryAction {
    /** Retry a requirement through the regular request coordinator. */
    public data class Request(public val permission: Permission) : PermissionRecoveryAction

    /** Open the requirement's relevant Settings recovery screen. */
    public data class OpenSettings(public val permission: Permission) : PermissionRecoveryAction
}

/**
 * Optional full-screen-friendly recovery content for several feature permissions.
 *
 * This component owns layout and Material3 defaults only. The application supplies localized
 * feature explanations and decides how actions are wired to its permission controller.
 */
@Composable
public fun PermissionRecoveryCenter(
    items: List<PermissionRecoveryItem>,
    onAction: (PermissionRecoveryAction) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = title ?: stringResource(Res.string.permissionx_recovery_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider()
            RecoveryItem(item, onAction)
        }
    }
}

@Composable
private fun RecoveryItem(
    item: PermissionRecoveryItem,
    onAction: (PermissionRecoveryAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(item.title, style = MaterialTheme.typography.titleMedium)
        Text(item.description, style = MaterialTheme.typography.bodyMedium)
        Text(item.status.toRecoveryStatus(), style = MaterialTheme.typography.labelMedium)
        if (
            item.status !is PermissionStatus.Granted && item.status !is PermissionStatus.NotRequired
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onAction(PermissionRecoveryAction.Request(item.permission)) }) {
                    Text(stringResource(Res.string.permissionx_action_try_again))
                }
                if (item.canOpenSettings) {
                    OutlinedButton(
                        onClick = {
                            onAction(PermissionRecoveryAction.OpenSettings(item.permission))
                        }
                    ) {
                        Text(stringResource(Res.string.permissionx_action_open_settings))
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatus.toRecoveryStatus(): String =
    when (this) {
        PermissionStatus.Granted -> stringResource(Res.string.permissionx_status_allowed)
        PermissionStatus.NotRequired -> stringResource(Res.string.permissionx_status_not_required)
        is PermissionStatus.Denied -> stringResource(Res.string.permissionx_status_denied)
        is PermissionStatus.Limited -> stringResource(Res.string.permissionx_status_limited)
        is PermissionStatus.Misconfigured ->
            stringResource(Res.string.permissionx_status_misconfigured)
        is PermissionStatus.Unavailable -> stringResource(Res.string.permissionx_status_unavailable)
    }
