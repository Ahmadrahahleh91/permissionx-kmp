# ADR-019: Use small published modules with one-way dependencies

## Status

Accepted.

## Decision

`permissionx-core` is pure Kotlin; `permissionx-android` owns Android inspection; Compose,
Material3, preview testing, consumer testing, and lint have separate published modules. Dependency
direction is `material3 -> compose -> android -> core`.

## Consequences

Consumers select only the UI/testing dependencies they need, and platform behavior is isolated
from domain plans for fast JVM testing.
