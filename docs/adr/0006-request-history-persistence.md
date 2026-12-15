# ADR-006: Persist request attempts only

## Status

Accepted.

## Decision

The default Android host stores a Boolean request-attempt marker per stable `PermissionId` in
private `SharedPreferences`. It stores no grant state, feature copy, callback, Activity reference,
analytics, or personally identifying data.

## Consequences

History survives a process restart solely to support conservative rationale/recovery inference.
Clearing app data resets it, and platform access is always checked again.
