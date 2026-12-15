# ADR-009: Do not ship a suspend-only request API

## Status

Accepted for 0.1.

## Decision

Requests use callbacks and snapshot state. A suspend facade is deferred until its cancellation,
host disappearance, Settings return, and process recreation contract has device-test coverage.

## Consequences

The current public contract does not suggest that a coroutine can safely outlive the Activity Result
owner. A future additive suspend API remains possible.
