package io.github.ahmadrahahleh91.permissionx.catalog

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.ahmadrahahleh91.permissionx.*
import io.github.ahmadrahahleh91.permissionx.compose.PermissionManager
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptConfiguration
import io.github.ahmadrahahleh91.permissionx.compose.rememberPermissionManager
import io.github.ahmadrahahleh91.permissionx.material3.rememberPermissionState
import io.github.ahmadrahahleh91.permissionx.material3.rememberPermissionsState
import io.github.ahmadrahahleh91.permissionx.material3.PermissionStatusRow
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable private data object Home : NavKey
@Serializable private data class Example(val id: String) : NavKey
private val navigationConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule { polymorphic(NavKey::class) {
        subclass(Home::class, Home.serializer()); subclass(Example::class, Example.serializer())
    } }
}
private data class Item(val id: String, val title: String, val description: String, val permission: Permission)
private val items = listOf(
    Item("camera", "Camera", "Scan a code or capture a photo.", Permission.Camera),
    Item("microphone", "Microphone", "Record a voice message.", Permission.Microphone),
    Item("photos", "Photo library", "Full or selected photo and video access.", Permission.VisualMedia(images = true, videos = true)),
    Item("contacts", "Contacts", "Choose people from your contacts.", Permission.Contacts),
    Item("notifications", "Notifications", "Receive reminders and updates.", Permission.Notifications),
    Item("location", "Precise location", "Request foreground location access.", Permission.Location(LocationPrecision.Precise)),
    Item("approximate", "Approximate location", "Use a lower precision requirement.", Permission.Location(LocationPrecision.Approximate)),
    Item("background", "Background location", "Explore staged access on Android; iOS support is deferred.", Permission.Location(LocationPrecision.Precise, background = true)),
    Item("bluetooth", "Bluetooth scanning", "Explore nearby-device permissions on Android.", Permission.Bluetooth.Scan),
    Item("wifi", "Nearby Wi-Fi", "Check SDK-dependent access on Android.", Permission.NearbyWifi),
    Item("overlay", "Overlay access", "Android Settings-gated special access.", Permission.Special.DrawOverOtherApps),
)
private val light = lightColorScheme(primary = Color(0xFF3860A6), onPrimary = Color.White, primaryContainer = Color(0xFFDCE7FF), onPrimaryContainer = Color(0xFF162F5D), secondaryContainer = Color(0xFFE3E9F4), surface = Color(0xFFF8F9FF))
private val dark = darkColorScheme(primary = Color(0xFFAEC6FF), onPrimary = Color(0xFF153567), primaryContainer = Color(0xFF294776), onPrimaryContainer = Color(0xFFDCE7FF), secondaryContainer = Color(0xFF34435B), surface = Color(0xFF111923))

@Composable public fun PermissionXCatalogApp() {
    val stack = rememberNavBackStack(navigationConfiguration, Home)
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) dark else light) {
        Surface(Modifier.fillMaxSize()) {
            // Attach once for the entire catalog so Settings return is observed even between pages.
            val manager = rememberPermissionManager()
            NavDisplay(backStack = stack, onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) }, entryProvider = entryProvider {
                entry<Home> { HomeScreen { stack.add(Example(it)) } }
                entry<Example> { route ->
                    val item = items.firstOrNull { it.id == route.id }
                    Screen(item?.title ?: when(route.id) { "voice" -> "Voice message"; "sandbox" -> "State laboratory"; "custom" -> "Custom prompt"; else -> "Permission guide" }, { if (stack.size > 1) stack.removeAt(stack.lastIndex) }) {
                        when(route.id) {
                            "voice" -> VoiceScenario(manager)
                            "sandbox" -> Sandbox()
                            "custom" -> CustomScenario(manager)
                            "guide" -> Guide()
                            else -> if (item != null) SingleScenario(item, manager) else Text("Unknown example.")
                        }
                    }
                }
            })
        }
    }
}
@Composable private fun Screen(title: String, back: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        if (back != null) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = back) { Text("‹ Back") }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}
@Composable private fun Panel(title: String, description: String? = null, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (description != null) Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}
@Composable private fun Tile(title: String, description: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
@Composable private fun HomeScreen(open: (String) -> Unit) = Screen("PermissionX") {
    var search by rememberSaveable { mutableStateOf("") }
    Text("PermissionX", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("KOTLIN MULTIPLATFORM", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("Access with confidence.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("One permission API. Native system dialogs. Clear recovery states.", color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("ANDROID + iOS  /  0.2.0 ALPHA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
    OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text("Search permissions") }, singleLine = true, shape = RoundedCornerShape(14.dp))
    if (search.isBlank()) {
        Text("Real-world flows", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Tile("Voice message", "Required microphone + optional notifications") { open("voice") }
        Tile("Custom education", "Application-owned rationale and recovery UI") { open("custom") }
        Tile("State laboratory", "Inspect deterministic states without system dialogs") { open("sandbox") }
    }
    Text("Permission explorer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    val visible = items.filter { (it.title + " " + it.description).contains(search, ignoreCase = true) }
    visible.forEach { item -> Tile(item.title, item.description) { open(item.id) } }
    if (visible.isEmpty()) Text("No matching permissions.")
    if (search.isBlank()) Tile("Integration guide", "Manifest, Info.plist, platform differences") { open("guide") }
}
@Composable private fun SingleScenario(item: Item, manager: PermissionManager) {
    var explain by rememberSaveable { mutableStateOf(false) }
    val state = rememberPermissionState(item.permission, manager, PermissionPromptConfiguration(showRationaleBeforeRequest = explain, rationaleBeforeTitle = "Allow ${item.title.lowercase()}?", rationaleBeforeDescription = item.description))
    Panel("Live permission", "This screen reads the actual operating-system authorization state. No data is captured.") {
        PermissionStatusRow(state, item.title, item.description)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Explain before requesting", Modifier.weight(1f)); Switch(explain, { explain = it })
        }
        OutlinedButton(onClick = { state.refresh() }, modifier = Modifier.fillMaxWidth()) { Text("Refresh status") }
    }
    Panel("State inspector") {
        Text("Status: ${state.status}")
        Text("Granted: ${state.isGranted}   ·   Can use: ${state.canUse}")
        Text("Limited: ${state.isLimited}   ·   Settings: ${state.needsSettings}")
        Text("Last request: ${state.lastResult?.status ?: "Not requested"}", style = MaterialTheme.typography.bodySmall)
    }
    if (state.canUse) Panel("Ready") { Text("The feature can continue. This catalog does not access your personal content.") }
}
@Composable private fun VoiceScenario(manager: PermissionManager) {
    val state = rememberPermissionsState(required = setOf(Permission.Microphone), optional = setOf(Permission.Notifications), manager = manager, promptConfiguration = PermissionPromptConfiguration(showRationaleBeforeRequest = true, rationaleBeforeTitle = "Send a voice message", rationaleBeforeDescription = "Microphone access is required to record. Notifications are optional."))
    Panel("Voice message", "A real feature may depend on more than one permission. Optional denial must not block recording.") {
        Text("Microphone · Required", fontWeight = FontWeight.Medium); Text(state.status(Permission.Microphone).toString())
        HorizontalDivider()
        Text("Notifications · Optional", fontWeight = FontWeight.Medium); Text(state.status(Permission.Notifications).toString())
        Button(onClick = { state.request() }, modifier = Modifier.fillMaxWidth()) { Text("Continue to recorder") }
        OutlinedButton(onClick = { state.refresh() }, modifier = Modifier.fillMaxWidth()) { Text("Refresh permissions") }
    }
    Panel("Feature readiness") {
        Text(if (state.canContinue) "Ready to record" else "Microphone access is needed")
        Text("Required denied: ${state.deniedRequired.size} · Optional denied: ${state.deniedOptional.size}")
        Text("Last request completed: ${state.lastResult?.completed ?: false}")
    }
}
@Composable private fun CustomScenario(manager: PermissionManager) {
    val state = rememberPermissionState(Permission.Camera, manager, PermissionPromptConfiguration(showRationaleBeforeRequest = true, rationaleBeforeContent = {
        AlertDialog(onDismissRequest = { dismiss() }, title = { Text("Scan your code") }, text = { Text("Allow camera access to enable the scanner. No photos are saved by this example.") }, confirmButton = { Button(onClick = { confirm() }) { Text("Enable camera") } }, dismissButton = { TextButton(onClick = { dismiss() }) { Text("Not now") } })
    }))
    Panel("Custom permission education", "The permission engine is unchanged. The application controls the explanation UI.") {
        PermissionStatusRow(state, "QR scanner", "Camera access enables the scanner.")
    }
}
@Composable private fun Sandbox() {
    val choices = listOf("Granted" to PermissionStatus.Granted, "Not required" to PermissionStatus.NotRequired, "Request" to PermissionStatus.Denied(), "Rationale" to PermissionStatus.Denied(PermissionAction.ShowRationale), "Settings" to PermissionStatus.Denied(PermissionAction.OpenSettings), "Limited" to PermissionStatus.Limited(LimitedPermission.SelectedVisualMedia, PermissionAction.OpenSettings), "Unavailable" to PermissionStatus.Unavailable(UnavailableReason.UnsupportedPermission), "Misconfigured" to PermissionStatus.Misconfigured(ConfigurationIssue.MissingPrerequisite("Example missing configuration")))
    var selected by rememberSaveable { mutableStateOf(0) }
    val fake = remember(selected) { PermissionManager.preview(mapOf(Permission.Camera.id to choices[selected].second)) }
    val state = rememberPermissionState(Permission.Camera, fake, PermissionPromptConfiguration())
    Panel("Choose a simulated status", "No native permission request runs in this laboratory.") {
        choices.forEachIndexed { index, choice -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { RadioButton(selected == index, { selected = index }); Text(choice.first) } }
    }
    Panel("Live preview") { PermissionStatusRow(state, "Example feature", "Inspect the actual shared permission component."); Text(state.status.toString()) }
}
@Composable private fun Guide() {
    Panel("Android") { Text("Declare each requested capability in the application's AndroidManifest.xml. Runtime, special access and SDK mappings remain in permissionx-android.") }
    Panel("iOS") { Text("Add purpose descriptions to Info.plist: camera, microphone, photo library, contacts and location when in use. Notifications do not need a usage description. Requests must originate from visible user interaction.") }
    Panel("Cross-platform limits") { Text("iOS does not expose every Android permission. Unsupported capabilities return Unavailable instead of pretending to be granted. Limited access does not satisfy full-access requirements.") }
}
