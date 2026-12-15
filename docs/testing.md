# Testing

`permissionx-testing` provides deterministic states and assertions. `permissionx-compose-testing`
creates a preview/test manager without a real Activity Result registry:

```kotlin
val manager = previewPermissionManager(
    PreviewPermissionStatus(Permission.Camera, PermissionStatus.Granted),
)
```

JVM tests cover Activity-scoped manager reuse, batching, required/optional results, queues, denial
transitions, Settings recovery, prompt ownership, separate foreground/background stages, blocked
prerequisites, limited-state recovery actions, callback-free snapshot restoration, resolver
transitions, partial permissions, and rationale inference. API 37 instrumentation builds cover
local-network resolution and Material3 prompt semantics. Real dialog and process-death execution
still belongs in the managed-device CI matrix.
