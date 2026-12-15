# ADR-005: Infer recovery conservatively

## Status

Accepted.

## Decision

`Denied.nextAction` is `Request` before a recorded attempt. After an attempt it becomes
`ShowRationale` when Android recommends explanation, or `OpenSettings` when Android is not expected
to show the runtime dialog again. Missing Activity context stays conservative. The interface never
calls this permanent denial.

## Consequences

Recovery UI can be offered without treating a first request, policy block, or OEM behavior as a
guaranteed “don't ask again” decision.
