# ADR-008: Compose API is host, state, and controller

## Status

Superseded by ADR-023.

## Decision

The original decision required a content host and a separate plan/controller interface.

## Consequences

The host made application layout part of the permission interface and allowed rationale requests to
stall when no renderer consumed controller presentation state.
