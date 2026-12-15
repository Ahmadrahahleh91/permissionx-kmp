# PermissionX engineering design

## Product decision

PermissionX presents a small Compose interface and keeps Android permission differences inside a
deep implementation. It does not require a provider around application content and it does not
expose request-plan DSL concepts to common callers.

```text
feature event
   ↓
PermissionState / PermissionsState
   ↓
PermissionManager
   ├─ one Activity-scoped queue shared by default states
   ├─ current-state check and manifest validation
   ├─ runtime batching and request serialization
   ├─ foreground/background staging
   ├─ rationale and Settings prompt state
   └─ lifecycle refresh
   ↓
Android runtime dialog or safe Settings destination
```

## Public interface

```kotlin
val camera = rememberPermissionState(Permission.Camera)
PermissionPrompt(camera)
Button(onClick = camera::request) { Text("Scan") }
```

For a feature group:

```kotlin
val voiceMessage = rememberPermissionsState(
    required = setOf(Permission.Microphone),
    optional = setOf(Permission.Notifications),
)
PermissionPrompt(voiceMessage)
```

`Permission` is semantic and Android-version aware. `PermissionStatus` describes current state.
`PermissionResult` and `PermissionsResult` describe the result of an operation.

## Prompt state

`PermissionPrompt.Rationale` and `PermissionPrompt.SettingsRequired` are observable state. The
Material3 renderer is optional. A custom renderer receives the same state and actions. A remember
function never emits hidden UI. A prompt is visible through the manager and through the state that
owns its request; unrelated sibling states observe `null` and cannot render the same dialog.

`PermissionPromptConfiguration` can opt into `showRationaleBeforeRequest = true`, which emits
`RationaleBeforeRequest` before each runtime batch, including the first ask. The configuration also
owns default copy or complete custom UI for pre-request rationale, retry rationale, and Settings
recovery. The option is part of request identity and the saved descriptor. Confirmation launches the
batch; dismissal cancels the active request without recording a native attempt.

## Multi-permission rules

- Compatible runtime items launch in one `RequestMultiplePermissions` call.
- Required denial makes `canContinue` false; optional denial does not.
- One rationale prompt summarizes the pending compatible permissions.
- Settings items are presented as recovery actions and are opened one at a time by user choice.
- Already satisfied, not-required, unavailable, and misconfigured items do not launch system UI.
- A background `Permission.Location` inserts the matching foreground permission automatically.
- Foreground and background location always run as separate stages, including API 29 where both
  stages use native runtime dialogs.
- If a prerequisite is denied, the dependent item reports `blockedBy`; it is not mislabeled as a
  manifest error and does not incorrectly recommend Settings.

## Denial semantics

The library stores only whether it previously started a request. It combines that fact with
Android's rationale signal to recommend `Request`, `ShowRationale`, or `OpenSettings`. It never
claims certainty through a `PermanentlyDenied` state.

## Permission and capability separation

`Permission.Notifications` represents `POST_NOTIFICATIONS` where required. App-level notification
enablement is checked separately through `AndroidPermissionChecker.areAppNotificationsEnabled()`.
Bluetooth/location service enablement and notification-channel state are capabilities, not runtime
permission statuses.

## Lifecycle and concurrency

Activity Result launchers are registered during composition. Every default state in an Activity
receives the same internally retained manager, so requests serialize without a content host or an
explicit manager parameter. Requests start only from events. Identical active requests from one
state coalesce, distinct requests queue, and Settings returns refresh observed state on `ON_RESUME`.
System UI cannot be cancelled programmatically.

The manager saves callback-free request descriptors, request stages, prompt ownership, and the
stable Activity Result key. It restores and reconciles them from current Android state after
recreation. Lambdas are deliberately not serialized; restored completion is delivered through
`lastResult`, while callbacks registered before process death cannot run.

## Testing

The interface is the test surface. JVM tests cover Activity-level manager sharing, batching, mixed
results, rationale, Settings recovery, prompt ownership, cancellation, staged prerequisites,
limited-state actions, snapshot restoration, resolver transitions, and request history. Device
tests remain necessary for real Android dialog delivery after process death, partial grants, API
transitions, and OEM Settings behavior.

## Modules

Core defines data. Android resolves and checks it. Compose separates public state facades, Activity
binding, platform access, request orchestration, and persisted snapshot encoding. Material3 renders
optional prompts. Testing modules provide deterministic state. The previous lint rule was removed
because background staging is now valid and automatic rather than a caller error.
