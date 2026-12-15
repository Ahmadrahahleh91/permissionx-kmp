# ADR-003: Separate runtime, Settings, and manifest-only mechanisms

## Status

Accepted.

## Decision

The Android resolver maps every `Permission` to exactly one resolution family: runtime,
Settings-gated special access, manifest-only, not required, or unavailable. The Compose coordinator
uses Activity Result only for runtime names; it opens a verified Settings intent only for special
access; and it completes manifest-only/unavailable requirements without showing platform UI.

## Consequences

This prevents a misleading “all permissions are runtime dialogs” abstraction and keeps Settings
round trips, policy-restricted access, and normal declarations observable in one truthful status
model.
