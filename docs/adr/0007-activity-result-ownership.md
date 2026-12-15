# ADR-007: Compose host owns Activity Result registration

## Status

Accepted.

## Decision

`rememberPermissionManager()` registers `RequestMultiplePermissions` during composition and binds
it to one Activity-scoped, lifecycle-aware controller. An internal ViewModel and `SavedStateHandle`
retain only the coordinator and callback-free request descriptor; applications do not need to
create a ViewModel or provider. Public APIs expose commands and state, never an
`ActivityResultLauncher`.

## Consequences

Registration is lifecycle-correct and feature code cannot accidentally register launchers during a
click. Requests remain event-driven, default states serialize automatically, and the public
interface remains independent of application-owned ViewModels.
