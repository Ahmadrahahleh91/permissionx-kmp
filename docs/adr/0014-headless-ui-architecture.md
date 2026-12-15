# ADR-014: Keep orchestration headless

## Status

Accepted.

## Decision

Core and Android modules expose permissions, statuses, diagnostics, results, and rationale state.
They never render copy or pick a product navigation path. Material3 is an optional renderer and
applications own purpose text and recovery decisions.

## Consequences

Custom design systems and non-Material applications use the same orchestration behavior without
copying platform logic.
