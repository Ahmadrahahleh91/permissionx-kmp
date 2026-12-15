# ADR-023: State-driven Compose interface without a content host

## Status

Accepted.

## Decision

Use `rememberPermissionState` and `rememberPermissionsState` as the primary interface. Prompt UI is
observable through `pendingPrompt` and rendered by a sibling `PermissionPrompt(state)` composable or
an application-owned renderer. No provider wraps application content. Required/optional sets are
direct parameters, compatible runtime permissions batch internally, and background location inserts
its foreground prerequisite automatically.

## Consequences

The common interface is smaller and follows unidirectional Compose state. UI emission remains
explicit rather than hidden inside a remember function. Applications with several independently
remembered states automatically share one Activity-retained `PermissionManager`. They may still
pass an explicit manager for previews or specialized ownership. A state observes only prompts
created by its own request; the manager exposes the global prompt for one centralized renderer.
Material3 remains optional.
