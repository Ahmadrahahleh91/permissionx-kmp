# ADR-021: Restore in-flight descriptors without serializing callbacks

## Status

Accepted.

## Decision

The Activity-retained manager persists a callback-free descriptor containing the active request,
pending queue, current runtime batch or Settings round trip, prompt ownership, and a stable Activity
Result registry key. A recreated host registers that key again, refreshes real platform state, and
continues the saved stage.

The snapshot never contains callbacks, launchers, Activities, Contexts, or cached grant truth.
Completion after process recreation is observable through the requesting state's `lastResult`.
Callbacks captured before process death cannot be invoked and are not part of the guarantee.

## Consequences

Configuration changes retain one coordinator and do not create parallel launchers. Process
recreation can recover orchestration state without attempting to serialize application closures.
Applications that need to resume business work should observe `lastResult` and keep their own
feature state saveable. Real system-dialog delivery after process death still requires device tests.
