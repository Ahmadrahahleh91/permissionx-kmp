# Recovery UI

Recovery is an application decision. `openRecoverySettings()` chooses a safe, resolvable Settings
screen for the given semantic requirement. Returning from Settings triggers a platform recheck.

`permissionx-material3` offers `PermissionStatusRow`, `PermissionRationaleDialog`, and
`PermissionRecoveryCenter`. These components supply layout and accessible defaults, while the app
supplies every feature explanation, labels where needed, and action wiring.
