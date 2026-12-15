# Device acceptance checks

- [ ] Gradle sync with SDK 37 and selected AGP version.
- [ ] JVM core tests; Android unit tests; Android catalog assemble.
- [ ] Kotlin/Native simulator and device framework compilation.
- [ ] Xcode catalog runs with full screen and no plist sanity error.
- [ ] Camera / microphone: first allow, deny, request again, recovery, return from Settings.
- [ ] Photos: full access, selected access (Limited), denial; images/videos share native Photos authorization on iOS.
- [ ] Contacts: full access, denied, limited where OS supports it.
- [ ] Notifications: asynchronous initial check, allow and deny, Settings refresh.
- [ ] Foreground location: precise and approximate, denied, services disabled, Settings return.
- [ ] Unsupported capability returns Unavailable on iOS without any system dialog.
- [ ] Group: required microphone + optional notifications, optional denial does not block the feature.
- [ ] Rationale: confirm, dismiss; no duplicate dialogs on repeated taps.
- [ ] Android background location and special access flows remain functional.
- [ ] Android Activity recreation and process recreation regression tests.
- [ ] Sandbox never opens native system dialogs.
- [ ] Missing usage description or manifest entry produces a configuration issue.
- [ ] Light/dark UI, safe area, localized prompts, RTL device language.
- [ ] Maven local publication and consumer project integration; API baseline regeneration.
