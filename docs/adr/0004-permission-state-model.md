# ADR-004: Use a small fresh access-state model

## Status

Accepted.

## Decision

`PermissionStatus` contains only `Granted`, `NotRequired`, `Denied(nextAction)`, `Limited`,
`Unavailable`, and `Misconfigured`. It is a fresh observation; `PermissionsResult` records a
completed command. The model deliberately has no `PermanentlyDenied` or guessed system-dialog
dismissal state.

## Consequences

Consumers can distinguish usable, partial, unavailable, and malformed-app states without being
promised Android certainty that the platform does not provide.
