# ADR-018: Start lint with one high-confidence rule

## Status

Superseded by ADR-023.

## Decision

The original lint rule rejected direct background-location requests.

## Consequences

Background location is now represented by `Permission.Location(background = true)` and staged
automatically, so the old call pattern and lint module are no longer part of the build.
