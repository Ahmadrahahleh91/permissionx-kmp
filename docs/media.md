# Media

Visual media resolves to legacy external storage on older Android versions and to granular image
and video permissions on API 33+. On API 34+, selected photos/videos are represented as
`Limited(SelectedVisualMedia, nextAction)` rather than a full grant. The explicit action tells the
manager whether Android can show another request, should first show rationale, or requires Settings.
When declared, the selected-media runtime name is included as an optional request name.

Use Photo Picker or Storage Access Framework directly when the application only needs user-selected
data. PermissionX documents those privacy-preserving choices but does not expose non-executable
picker recommendations through permission state.
