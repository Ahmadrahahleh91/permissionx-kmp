package io.github.ahmadrahahleh91.permissionx.catalog

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.ahmadrahahleh91.permissionx.LocationPrecision
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptConfiguration
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptScope
import io.github.ahmadrahahleh91.permissionx.compose.PermissionState
import io.github.ahmadrahahleh91.permissionx.compose.PermissionsState
import io.github.ahmadrahahleh91.permissionx.material3.rememberPermissionState as rememberMaterial3PermissionState
import io.github.ahmadrahahleh91.permissionx.material3.rememberPermissionsState as rememberMaterial3PermissionsState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) { PermissionCatalog() }
            }
        }
    }
}

@Composable
private fun PermissionCatalog() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("PermissionX", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Explore single and multiple permission requests, full-screen education, and custom recovery dialogs.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        item { ReasonDialogScenario() }
        item { MultiplePermissionsScenario() }
        item { FullScreenPromptScenario() }
        item { CustomDialogsScenario() }
    }
}

@Composable
private fun ReasonDialogScenario() {
    val camera =
        rememberMaterial3PermissionState(
            permission = Permission.Camera,
            promptConfiguration =
                PermissionPromptConfiguration(
                    showRationaleBeforeRequest = true,
                    rationaleBeforeTitle = "Camera runtime permission",
                    rationaleBeforeDescription =
                        "Android will show its native Camera permission dialog after you continue.",
                    rationaleTitle = "Camera permission is still needed",
                    rationaleDescription = "Allow Camera to request the runtime permission again.",
                    settingsTitle = "Enable Camera",
                    settingsDescription =
                        "Android will not show the Camera dialog again. Enable it in app settings.",
                ),
        )
    SinglePermissionScenario(
        title = "Single runtime permission",
        description = "Use when one feature needs one permission and should manage one focused request flow.",
        action = "Request Camera",
        state = camera,
    )
}

@Composable
private fun MultiplePermissionsScenario() {
    val state =
        rememberMaterial3PermissionsState(
            required = setOf(Permission.Microphone),
            optional = setOf(Permission.Notifications),
            promptConfiguration =
                PermissionPromptConfiguration(
                    showRationaleBeforeRequest = true,
                    rationaleBeforeTitle = "Voice message permissions",
                    rationaleBeforeDescription =
                        "Microphone records your message. Notifications are optional for upload progress.",
                    rationaleTitle = "Try recording again",
                    rationaleDescription = "Microphone access is needed to record a voice message.",
                    settingsTitle = "Enable microphone in Settings",
                    settingsDescription = "Enable Microphone to record voice messages.",
                ),
        )

    MultiPermissionScenario(
        title = "Multiple runtime permissions",
        description = "Use when one feature needs several permissions and they should be requested together.",
        action = "Request permissions",
        state = state,
    )
}

@Composable
private fun FullScreenPromptScenario() {
    val contacts =
        rememberMaterial3PermissionState(
            permission = Permission.Contacts,
            promptConfiguration =
                PermissionPromptConfiguration(
                    showRationaleBeforeRequest = true,
                    rationaleBeforeContent = { FullScreenEducation(this) },
                ),
        )
    SinglePermissionScenario(
        title = "Full-screen prompts",
        description = "Use when the first explanation needs a branded or full-screen experience.",
        action = "Explain contact access",
        state = contacts,
    )
}

@Composable
private fun CustomDialogsScenario() {
    val location =
        rememberMaterial3PermissionState(
            permission = Permission.Location(LocationPrecision.Precise),
            promptConfiguration =
                PermissionPromptConfiguration(
                    rationaleContent = { RetryPermissionDialog(this) },
                    settingsContent = { SettingsPermissionDialog(this) },
                ),
        )

    SinglePermissionScenario(
        title = "Custom dialogs",
        description = "Replace the dialog Android recommends after denial, and the dialog shown before opening app settings.",
        action = "Request location",
        state = location,
    )
}

@Composable
private fun SinglePermissionScenario(
    title: String,
    description: String,
    action: String,
    state: PermissionState,
) {
    val context = LocalContext.current
    ScenarioCard(title, description) {
        PermissionStatusPanel(
            permission = state.permission,
            status = state.status,
        )
        Button(
            onClick = {
                if (state.isGranted) {
                    Toast.makeText(context, "${state.permission.exampleLabel()} is already allowed.", Toast.LENGTH_SHORT).show()
                } else {
                    state.request()
                }
            }
        ) {
            Text(action)
        }
    }
}

@Composable
private fun FullScreenEducation(scope: PermissionPromptScope) {
    Dialog(
        onDismissRequest = scope::dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text("Why we need your contacts", style = MaterialTheme.typography.headlineMedium)
                Text("Choose a recipient without entering their phone number manually.")
                Text("Requested: ${scope.prompt.permissions.joinToString { it.id.value }}")
                Button(onClick = scope::confirm) { Text("Continue") }
                Button(onClick = scope::dismiss) { Text("Not now") }
            }
        }
    }
}

@Composable
private fun RetryPermissionDialog(scope: PermissionPromptScope) {
    AlertDialog(
        onDismissRequest = scope::dismiss,
        title = { Text("Location still needed") },
        text = { Text("Location confirms the check-in. You can let Android ask for it again.") },
        confirmButton = { TextButton(onClick = scope::confirm) { Text("Try again") } },
        dismissButton = { TextButton(onClick = scope::dismiss) { Text("Not now") } },
    )
}

@Composable
private fun SettingsPermissionDialog(scope: PermissionPromptScope) {
    AlertDialog(
        onDismissRequest = scope::dismiss,
        title = { Text("Enable location in Settings") },
        text = { Text("Android needs you to enable Location from the app settings before continuing.") },
        confirmButton = { TextButton(onClick = scope::confirm) { Text("Open Settings") } },
        dismissButton = { TextButton(onClick = scope::dismiss) { Text("Not now") } },
    )
}

@Composable
private fun MultiPermissionScenario(
    title: String,
    description: String,
    action: String,
    state: PermissionsState,
) {
    val context = LocalContext.current
    ScenarioCard(title, description) {
        state.statuses.forEach { (permission, status) ->
            PermissionStatusPanel(
                permission = permission,
                status = status,
            )
        }
        Button(
            onClick = {
                if (state.canContinue) {
                    Toast.makeText(context, "Permissions are already available.", Toast.LENGTH_SHORT).show()
                } else {
                    state.request()
                }
            }
        ) { Text(action) }
    }
}

@Composable
private fun ScenarioCard(
    title: String,
    description: String,
    content: @Composable () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("What this demonstrates", style = MaterialTheme.typography.labelLarge)
                    Text(description, style = MaterialTheme.typography.bodyMedium)
                }
            }
            content()
        }
    }
}

@Composable
private fun PermissionStatusPanel(
    permission: Permission,
    status: PermissionStatus,
) {
    val label =
        when (status) {
            PermissionStatus.Granted -> "Allowed"
            PermissionStatus.NotRequired -> "Not required"
            is PermissionStatus.Denied -> "Needs permission"
            is PermissionStatus.Limited -> "Limited access"
            is PermissionStatus.Misconfigured -> "App configuration issue"
            is PermissionStatus.Unavailable -> "Unavailable"
        }
    Text("${permission.exampleLabel()}: $label", style = MaterialTheme.typography.bodyMedium)
}

private fun Permission.exampleLabel(): String =
    when (this) {
        Permission.Camera -> "Camera"
        Permission.Microphone -> "Microphone"
        Permission.Notifications -> "Notifications"
        Permission.Contacts -> "Contacts"
        is Permission.Location -> "Precise location"
        else -> id.value
    }
