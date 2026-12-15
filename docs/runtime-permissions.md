# Runtime permissions

`PermissionManager` resolves semantic `Permission` values to Android manifest names, validates the
merged manifest, and batches compatible unresolved runtime permissions through
`RequestMultiplePermissions`.

```kotlin
val callSetup = rememberPermissionsState(
    required = setOf(Permission.Camera, Permission.Microphone),
    optional = setOf(Permission.Notifications),
)
```

Already granted and not-required items are skipped. Mixed results remain separate. Settings-gated
items are never silently mixed into an Android runtime request and are exposed as one recovery
prompt. The prompt belongs only to the state that initiated the active request. Background location
is expanded to foreground then background stages internally; the stages never share one runtime
launch, including on API 29.

Rapid identical requests coalesce; distinct requests queue. Returning from Settings triggers a
fresh check rather than assuming that the user changed anything.

If one permission in a feature is denied, every item still receives its own result. A background
location item whose foreground stage failed reports that prerequisite in `blockedBy`; it does not
pretend to be a configuration error or offer a Settings action that cannot yet succeed.
