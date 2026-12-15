# ADR-013: Centralize SDK and target-SDK resolution

## Status

Accepted.

## Decision

`AndroidPermissionResolver` owns device-SDK and target-SDK branching. In particular, local network
permission resolves to `ACCESS_LOCAL_NETWORK` only at device and target SDK 37+. Picker-based
privacy choices remain documentation rather than permission state.

## Consequences

Public feature code does not scatter `Build.VERSION` checks, and a future Android SDK transition
requires a catalog entry, resolver rule, test, and documentation update rather than an API redesign.
