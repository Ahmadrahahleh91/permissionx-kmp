# ADR-020: Use included build-logic convention plugins

## Status

Accepted.

## Decision

The repository follows the Compose Forms pattern: `build-logic/convention` is an included build,
versions live in `libs.versions.toml`, and compact module builds apply coherent Android, Compose,
documentation, publishing, and API-baseline conventions.

## Consequences

SDK levels, Java toolchain, publishing metadata, Compose setup, and test defaults are not copied
across modules. Direct convention plugin IDs avoid fragile version-catalog aliasing for included
build plugins.
