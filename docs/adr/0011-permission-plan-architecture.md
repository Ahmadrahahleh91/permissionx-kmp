# ADR-011: Keep permission plans data-only

## Status

Superseded by ADR-023.

## Decision

The original decision exposed required/optional entries and prerequisite edges through a DSL.

## Consequences

Callers had to understand orchestration internals. Required and optional sets now live directly on
`PermissionsState`, while known platform prerequisites are inserted by the implementation.
