# Migration from PermissionX Android to KMP

## Decisions

- Preserve original Android semantic models, permission resolver, checker, history, Settings navigator, and Activity Result request coordinator. Move common Compose state and Material components to `commonMain`; keep Android registry and SavedStateHandle logic in `androidMain`.
- Provide the same `PermissionManager` API using expect/actual. On iOS, a main-thread shared coordinator serializes one system request at a time. It refreshes observed permissions when the app becomes active and observes return from app Settings. No Android request history is used to infer iOS denial.
- iOS uses AVFoundation (camera/microphone), Photos, Contacts, UserNotifications, and CoreLocation through Kotlin/Native. This needs no CocoaPods, SwiftPM dependency, or app-owned Swift bridge beyond the standard catalog Compose host.
- Check for purpose strings before requesting relevant iOS permissions; missing keys return a configuration issue. Only supported system statuses map to granted. Limited Photos or approximate location when precise is required do not satisfy full access. Notifications status is async; an initial cached value is not a final authorization result.
- Background location, Bluetooth, calendar, motion, local network and specialized iOS permissions are deferred until their independent lifecycle, privacy and OS-specific semantics are implemented and device-tested. Unsupported Android capabilities never report granted on iOS.
- The shared resources retain the original 21 locale catalogs; missing six status messages in 12 locale catalogs have been translated and platform wording made neutral. Localized resources follow device locale, but catalog copy and developer-supplied permission labels/explanations are not automatically translated. Translation text needs human review before release.
- FormX's Compose Multiplatform, Navigation 3, wrapper, publishing and version catalog are the baseline. Android SDK 37 stays from the source permission library. JDK 21 daemon, 17 compilation target. Original Android public API baselines are archived and need regeneration following the KMP migration.
- The old Android-specific catalog and instrumented Material3 test are archived under docs. The original Android checker tests remain in the Android artifact; original coordinator tests are in `androidHostTest`. The original lint directory was not included in settings; it is preserved as historical source. It is not wired into the new release.

## iOS authorization details

Required Info.plist keys in the consuming application:

| Semantic capability | Usage description |
|---|---|
| Camera | NSCameraUsageDescription |
| Microphone | NSMicrophoneUsageDescription |
| VisualMedia | NSPhotoLibraryUsageDescription |
| Contacts / WriteContacts | NSContactsUsageDescription |
| Foreground Location | NSLocationWhenInUseUsageDescription |
| Notifications | None for local authorization; remote push registration is separate |

Always provide a truthful feature-specific purpose. Do not collect or request extra access just because it appears in the catalog. Do not interpret permission grant as evidence that camera hardware or other feature-specific services are available.

## Release gates

The code and resources have been migrated but platform builds must pass, iOS native interop must compile against Xcode, and each status/Settings round trip must be tested on devices before publishing. In-flight iOS requests are not persisted across process death; permission state is queried again when the app restarts. Android's original process restoration behavior is retained in source but needs regression testing. App Settings navigation is asynchronous on iOS. The original Android-only API dumps must be refreshed after validation.
