# Architecture

PermissionX keeps the behavior path separate from UI:

```text
feature event -> PermissionState -> manager queue -> runtime/Settings -> recheck
```

`permissionx-core` holds semantic permissions, statuses, results, prompts, and history contracts.
`permissionx-android` resolves SDK/target-SDK behavior and checks platform/manifest state.
`permissionx-compose` owns batching, Activity Result, prompt state, and lifecycle refresh. Material3
and testing artifacts are optional leaves. Dependency direction is
`material3 -> compose -> android -> core`.

The full rationale is in [engineering-design.md](engineering-design.md) and ADRs.
