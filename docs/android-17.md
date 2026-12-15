# Android 17 / API 37

For a device and application both at target SDK 37 or above, `LocalNetwork` resolves to
`ACCESS_LOCAL_NETWORK`. Earlier device/target combinations return `NotRequired`; the resolver never
requests that name for a legacy target.

The resolver advertises `DevicePicker` for local-network flows and `ContactPicker` for contacts on
API 37 where a narrow system-mediated flow satisfies the feature. Focused instrumentation tests run
against API 37 in CI. See [ADR-013](adr/0013-android-version-resolver.md).
