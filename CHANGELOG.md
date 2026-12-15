# KMP 0.2.0-alpha01

- Migrate shared permission contracts, Compose API and Material3 UI to KMP.
- Preserve Android engine and add initial native iOS permission adapter.
- Add shared Navigation 3 Catalog, Xcode host, and 21 complete resource catalogs.
- Alpha: platform compilation and device acceptance remain required.

# Changelog

All notable changes to this project are documented here.

## Unreleased

### Added

- Optional `showRationaleBeforeRequest` on single, grouped, and direct manager requests, with
  customizable education before the first native dialog and saved queue behavior.

- Multi-module Kotlin/Android/Compose foundation targeting Android 17 (API 37).
- Clear `Permission`, `PermissionStatus`, `PermissionState`, and structured result models.
- Android runtime resolver for media, location, notifications, nearby devices, and local network.
- State-driven rationale and Settings prompts without an application-content host.
- Batched required/optional requests, automatic background-location staging, and mixed results.
- Feature-oriented catalog scenarios, Preview/testing artifacts, Material3 recovery UI, and API
  baseline verification.
- Activity-scoped request coordination with saved in-flight descriptors and observable restored
  results.
- Automatic prompt rendering configured directly with remembered permission state, including
  separate pre-request, retry-rationale, and Settings-recovery copy or custom UI.
- Convenience permission-state properties for grants, limited access, request/Settings recovery,
  and current required/optional group status.

### Changed

- Replaced the original `Access*` naming and permission-plan DSL before public release.
- Separated `POST_NOTIFICATIONS` permission state from app-level notification enablement.
- Removed the obsolete background-location lint module because staging is now automatic.
- Made limited grants carry an explicit next action, scoped prompts to their requesting state, and
  report blocked prerequisites through `PermissionResult.blockedBy`.
- Split Compose state, Activity binding, platform access, orchestration, and snapshot encoding into
  focused implementation files.

### Notes

- `PermissionX` remains a working codename and is not ready for public Maven publication.
