# Custom UI

The Material3 remember functions provide an `AlertDialog` when `PermissionPromptConfiguration` is
passed to a remembered state. Compose, Core, and Android remain UI-free; applications can replace
the complete UI for each prompt state.

Configure copy for the default dialogs:

```kotlin
val state = rememberPermissionState(
    permission = Permission.Camera,
    promptConfiguration = PermissionPromptConfiguration(
        showRationaleBeforeRequest = true,
        rationaleBeforeTitle = "Use camera",
        rationaleBeforeDescription = "Camera access scans a QR code.",
        rationaleTitle = "Try camera again",
        rationaleDescription = "Allow camera access to retry.",
        settingsTitle = "Enable camera",
        settingsDescription = "Enable Camera from app settings.",
    ),
)
```

`rationaleBeforeContent`, `rationaleContent`, and `settingsContent` each replace the entire UI for
their own state. This allows dialogs, sheets, or full-screen UI:

```kotlin
PermissionPromptConfiguration(
    showRationaleBeforeRequest = true,
    rationaleBeforeContent = {
        FullScreenPermissionEducation(
            permissions = prompt.permissions,
            onContinue = ::confirm,
            onDismiss = ::dismiss,
        )
    },
    rationaleContent = { AppRetryDialog(onContinue = ::confirm, onDismiss = ::dismiss) },
    settingsContent = { AppSettingsSheet(onOpenSettings = ::confirm, onDismiss = ::dismiss) },
)
```

When no configuration is supplied, applications may still use `PermissionPrompt(state)` from the
optional Material3 module or render `pendingPrompt` directly. No provider, content wrapper,
Navigation, ViewModel, or dependency-injection framework is required.
