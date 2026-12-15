# ADR-022: Gate public API changes

## Status

Accepted.

## Decision

Kotlin/JVM modules use binary compatibility validation API dumps; Android AAR modules use checked
release API baselines generated from their public classes. CI runs both checks with formatting,
lint, unit tests, documentation, sample assembly, and API 37 instrumentation.

## Consequences

Public surface additions or removals are visible in review. Intentional baseline changes are an
explicit `apiDump`/`androidApiDump` update rather than an accidental release artifact.
