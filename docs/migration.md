# Migration

PermissionX is pre-1.0 and currently uses a working codename. Do not publish or depend on a final
Maven coordinate until the name collision review is complete.

Migrate from raw `requestPermissions` or launchers by replacing platform strings with `Permission`
values and moving calls to user events. Render `PermissionPrompt(state)` next to the feature UI;
no application-content provider is required. Use `rememberPermissionsState` for required and
optional permissions. Known Android stages are automatic.

Do not migrate Settings-gated access as if it were a runtime dialog. Use the corresponding semantic
requirement and let the result distinguish Settings, unavailable, and configuration cases.
