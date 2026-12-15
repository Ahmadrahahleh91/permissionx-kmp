# Permission matrix

The authoritative version matrix is [Appendix C](engineering-design.md#appendix-c--practical-permission-matrix).
It records semantic ID, manifest names, SDK transition, target-SDK condition, request mechanism,
partial/staged behavior, check mechanism, privacy alternative, Settings fallback, and policy note.

When Android adds a new access mechanism, update the catalog entry, resolver, unit/instrumentation
tests, this matrix, and the relevant feature document together.
