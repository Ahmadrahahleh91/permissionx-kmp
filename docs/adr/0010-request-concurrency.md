# ADR-010: Serialize requests with FIFO coalescing

## Status

Accepted.

## Decision

Each Activity has one FIFO coordinator shared by its default remembered states. Matching active or
pending requirements from the same state coalesce callbacks; requests from other states wait. A
result always rechecks platform state before the next request starts.

## Consequences

Rapid repeated taps cannot launch duplicate dialogs, and callback order follows the documented
queue rather than timing of Android UI.
