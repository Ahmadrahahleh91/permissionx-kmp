# ADR-015: Keep Material3 optional

## Status

Accepted.

## Decision

`permissionx-material3` depends on `permissionx-compose`; no lower module depends on Material3 or
a large icon artifact. Components accept application-owned titles/descriptions and inherit the
current `MaterialTheme`.

## Consequences

Consumers who use their own design system do not receive Material3 transitively, while consumers
who opt in get accessible default status, rationale, and recovery components.
