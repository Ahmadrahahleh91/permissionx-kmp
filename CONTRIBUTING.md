# Contributing

Thank you for contributing to the project.

## Local checks

Use JDK 17+ and install Android SDK 37. Run the same checks as CI before opening a pull request:

```sh
./gradlew --no-daemon check :samples:catalog:assembleDebug
```

When an intentional public API change is made, update the baselines separately before running the
normal check:

```sh
./gradlew --no-daemon apiDump androidApiDump
```

Review every baseline diff; it is a public contract change, not generated noise.

## Design rules

- Do not treat Settings, AppOps, roles, pickers, and dangerous runtime permissions as one mechanism.
- Keep `permissionx-core` free of Android and Compose dependencies.
- Never add dangerous permissions to a library manifest.
- Add SDK/target-SDK resolver tests for behavior changes.
- Requests originate from UI events; do not launch them during composition.
- Do not claim a definitive permanent denial from `shouldShowRequestPermissionRationale()`.

Read the [engineering design](docs/engineering-design.md) and ADRs before changing public behavior.
