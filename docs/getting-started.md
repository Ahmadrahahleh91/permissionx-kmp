# Getting started

Declare only permissions used by the application, then create state next to the feature UI:

```kotlin
val camera = rememberPermissionState(
    permission = Permission.Camera,
    promptConfiguration = PermissionPromptConfiguration(
        showRationaleBeforeRequest = true,
        rationaleBeforeTitle = "Open scanner",
        rationaleBeforeDescription = "Camera access scans the QR code.",
    ),
)

Button(onClick = camera::request) {
    Text("Open scanner")
}
```

With `permissionx-material3` installed, import its `rememberPermissionState` overload and pass
`PermissionPromptConfiguration` to render a Material3 `AlertDialog` automatically. Without it,
state remains headless and an application can render `pendingPrompt` itself.

For a feature needing more than one permission:

```kotlin
val permissions = rememberPermissionsState(
    required = setOf(Permission.Camera, Permission.Microphone),
    optional = setOf(Permission.Notifications),
    promptConfiguration = PermissionPromptConfiguration(
        showRationaleBeforeRequest = true,
        rationaleBeforeTitle = "Start live session",
        rationaleBeforeDescription = "Camera and microphone are required; notifications are optional.",
    ),
)

Button(onClick = permissions::request) { Text("Start live session") }
```

Inspect `lastResult`, `canContinue`, `deniedRequired`, `deniedOptional`, and `settingsRequired` for
feature behavior after the request.
