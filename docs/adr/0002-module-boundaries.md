# ADR-002: Model feature access rather than raw permission strings

## Status

Accepted.

## Decision

The public vocabulary is `Permission`: semantic built-ins such as camera, precise location,
and local network; `Runtime` as the dangerous-permission escape hatch; `ManifestOnly` for normal or
install-time declarations; and `Privileged` for access an ordinary app must not attempt. Each has a
stable `PermissionId` for plans and request history.

## Consequences

Feature code describes intended access rather than API-level strings. The Android resolver remains
the sole owner of SDK/target mapping, and normal or restricted access can never be accidentally
sent through an Activity Result runtime dialog.
