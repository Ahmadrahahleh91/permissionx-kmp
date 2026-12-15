# ADR-016: Launch only resolvable Settings intents

## Status

Accepted.

## Decision

`PermissionSettingsNavigator` creates specific Settings intents first, then documented fallbacks, and
checks `resolveActivity` before launch. On lifecycle resume the controller rechecks the underlying
adapter instead of assuming Settings changed access.

## Consequences

OEM and old-platform gaps become a deterministic unavailable result rather than an activity-launch
crash or a false grant.
