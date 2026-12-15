# ADR-017: Validate declarations before a request

## Status

Accepted.

## Decision

The Android checker reads the installed package's requested-permission list and compiled manifest
attributes where available before runtime or special access. Missing or expired `maxSdkVersion`
declarations become `Misconfigured`; `ManifestOnly` access is granted only when its declaration is
present. Library manifests do not inject dangerous permissions.

## Consequences

Consumers receive an actionable typed error rather than an unexplained absent system dialog. When
compiled XML cannot be read on a platform, the checker keeps the safe missing-declaration fallback.
