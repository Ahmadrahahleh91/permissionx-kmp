<div align="center">

<img src=".github/readme-mark.svg" alt="PermissionX project mark" width="88" height="88" />

# PermissionX KMP

**Permission requests and recovery flows for Kotlin Multiplatform.**

<p>
  <a href="https://gitlab.com/api/v4/projects/89599810/packages/maven/io/github/ahmadrahahleh91/permissionx-material3/0.2.0-alpha01/permissionx-material3-0.2.0-alpha01.pom"><img alt="GitLab Maven: 0.2.0-alpha01" src="https://img.shields.io/badge/GitLab-0.2.0--alpha01-985114?style=for-the-badge&amp;labelColor=27303F&amp;logo=gitlab&amp;logoColor=white"></a>
  <img alt="Kotlin: 2.4.10" src="https://img.shields.io/badge/Kotlin-2.4.10-985114?style=for-the-badge&amp;labelColor=27303F&amp;logo=kotlin&amp;logoColor=white">
  <img alt="Compose Multiplatform: 1.10.3" src="https://img.shields.io/badge/Compose-1.10.3-985114?style=for-the-badge&amp;labelColor=27303F&amp;logo=jetpackcompose&amp;logoColor=white">
  <img alt="Targets: Android / iOS" src="https://img.shields.io/badge/Targets-Android%20%2F%20iOS-475569?style=for-the-badge&amp;labelColor=27303F">
</p>

<p>
  <img alt="Requests: Grouped" src="https://img.shields.io/badge/Requests-Grouped-475569?style=flat-square&amp;labelColor=27303F">
  <img alt="Prompts: Material 3" src="https://img.shields.io/badge/Prompts-Material%203-475569?style=flat-square&amp;labelColor=27303F">
  <img alt="Tests: Fakes" src="https://img.shields.io/badge/Tests-Fakes-475569?style=flat-square&amp;labelColor=27303F">
  <a href="LICENSE"><img alt="License: Apache 2.0" src="https://img.shields.io/badge/License-Apache%202.0-475569?style=flat-square&amp;labelColor=27303F"></a>
</p>

[✨ Features](#features) · [📦 Install](#installation) · [🚀 Quick start](#quick-start) · [🧱 Architecture](#architecture)

[📱 Platform coverage](#platform-coverage) · [🧩 Modules](#modules) · [🧪 Testing](#testing) · [▶️ Sample app](#catalog) · [📚 Project links](#license-and-releases)

</div>

---

<a name="about-permissionx"></a>

## 🛡️ About PermissionX

Use one Compose API for Android and iOS permissions. Handle rationale, limited access and settings recovery in shared Kotlin, with optional Material 3 prompts and deterministic test fakes.

> **0.2.0-alpha01** is an alpha release. This KMP project is independent of the Android library with the same name.

<a name="features"></a>

## ✨ Features

| Capability | What you can build |
| --- | --- |
| 📋 **Single and grouped requests** | Ask on user action and define which permissions a feature requires. |
| 💬 **Rationale and recovery** | Explain the request, offer a retry where available, or give the user a path to system settings. |
| 🌓 **Limited and unavailable access** | Use the access provided by the OS and handle unsupported requests explicitly. |
| 🤖 **Android permission mapping** | Resolve media, location, notification and nearby-device requests according to the Android version. |
| 🎛️ **Compose UI** | Use localized Material 3 prompts or bring your own rationale and recovery UI. |
| 🧪 **Tests and previews** | Simulate grants, denials and limited access without a native permission dialog. |

<a name="installation"></a>

## 📦 Installation

Add the GitLab Maven repository to `settings.gradle.kts`. The published packages support anonymous downloads.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://gitlab.com/api/v4/projects/89599810/packages/maven")
            content { includeGroup("io.github.ahmadrahahleh91") }
        }
    }
}
```

Add the Material 3 integration to `commonMain` in your shared module's `build.gradle.kts`.

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.ahmadrahahleh91:permissionx-material3:0.2.0-alpha01")
        }
    }
}
```

Use `permissionx-compose` if your app renders its own rationale and settings prompts. Import the headless `rememberPermissionState` overload from the `permissionx.compose` package.

<a name="quick-start"></a>

## 🚀 Quick start

Declare `android.permission.CAMERA` in the Android manifest and add a camera purpose string under `NSCameraUsageDescription` in the iOS target's Info.plist. Request access when the user selects **Scan**.

```kotlin
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptConfiguration
import io.github.ahmadrahahleh91.permissionx.isSatisfied
import io.github.ahmadrahahleh91.permissionx.material3.rememberPermissionState

@Composable
fun ScanButton(onReady: () -> Unit) {
    val camera = rememberPermissionState(
        permission = Permission.Camera,
        promptConfiguration = PermissionPromptConfiguration(
            showRationaleBeforeRequest = true,
            rationaleBeforeTitle = "Scan a QR code",
            rationaleBeforeDescription = "Camera access enables the scanner.",
        ),
    )
    Button(onClick = {
        camera.request { result ->
            if (result.status.isSatisfied) onReady()
        }
    }) {
        Text("Scan")
    }
}
```

For a feature with several permissions, use `rememberPermissionsState` and declare which requests are required or optional. `canContinue` checks the required permissions. Model limited access explicitly when the feature can work with a subset of data.

<a name="handle-required-and-optional-permissions"></a>

### 📋 Handle required and optional permissions

A voice recorder can require the microphone and treat notification access as optional. Declare each permission in the native host as applicable, then use the group state to decide when the feature can continue.

```kotlin
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptConfiguration
import io.github.ahmadrahahleh91.permissionx.material3.rememberPermissionsState

@Composable
fun VoicePermissionButton(onReady: () -> Unit) {
    val permissions = rememberPermissionsState(
        required = setOf(Permission.Microphone),
        optional = setOf(Permission.Notifications),
        promptConfiguration = PermissionPromptConfiguration(
            showRationaleBeforeRequest = true,
            rationaleBeforeTitle = "Record a voice message",
        ),
    )

    Button(onClick = {
        if (permissions.canContinue) {
            onReady()
        } else {
            permissions.request {
                if (permissions.canContinue) onReady()
            }
        }
    }) {
        Text("Continue to recorder")
    }
}
```

Use `settingsRequired` to identify permissions that need settings recovery. The Material 3 overload presents the built-in prompts. The [catalog](samples/catalog/shared/src/commonMain/kotlin/io/github/ahmadrahahleh91/permissionx/catalog/CatalogApp.kt) also demonstrates headless prompts and a preview manager for test states.

<a name="choose-how-to-recover"></a>

### 🔁 Choose how to recover

| Result | UI behavior |
| --- | --- |
| Required permissions satisfied | Continue to the feature. Read `deniedOptional` to decide which optional capabilities to disable. |
| User can retry | Show your rationale where appropriate and let the user request again. |
| Settings required | Explain how the feature uses the permission and offer a way to open Settings. |
| Limited access | Use the available subset where your feature supports it. Check the recovery action before requesting broader access. |
| Unavailable | Offer a fallback for the current OS or device. |

Use the [rationale guide](docs/rationale.md) to customize education before a request and the [recovery UI guide](docs/recovery-ui.md) for Settings and headless prompt patterns.

<a name="architecture"></a>

## 🧱 Architecture

Compose manages request state. Platform adapters resolve the request for the active OS, and Material 3 adds optional rationale and recovery prompts.

```mermaid
flowchart TD
    m3["permissionx-material3<br/>Recovery prompts"] --> compose["permissionx-compose<br/>Request state"]
    compose --> core["permissionx-core<br/>Permissions and results"]
    compose --> android["permissionx-android<br/>Android adapter"]
    compose --> ios["permissionx-ios<br/>iOS adapter"]
    android --> core
    ios --> core
    classDef focal fill:#985114,color:#FFFFFF,stroke:#985114
    class core focal
```

<details>
<summary>🧭 What if the user denies an optional permission?</summary>

Check `canContinue` for the required set and read `deniedOptional` to disable only the optional capabilities. For limited access, use the available subset when the feature supports it.

</details>

**Explore further**

[Platform permission matrix](docs/permission-matrix.md) · [Custom prompts](docs/customization.md) · [Architecture decisions](docs/architecture.md)

<a name="modules"></a>

## 🧩 Modules

| Artifact | Use it for | Targets |
| --- | --- | --- |
| [`permissionx-core`](https://gitlab.com/api/v4/projects/89599810/packages/maven/io/github/ahmadrahahleh91/permissionx-core/0.2.0-alpha01/permissionx-core-0.2.0-alpha01.pom) | Semantic permissions, statuses and request results | Android, iOS, JVM |
| [`permissionx-android`](https://gitlab.com/api/v4/projects/89599810/packages/maven/io/github/ahmadrahahleh91/permissionx-android/0.2.0-alpha01/permissionx-android-0.2.0-alpha01.pom) | Android SDK mapping, history and settings navigation | Android |
| [`permissionx-ios`](https://gitlab.com/api/v4/projects/89599810/packages/maven/io/github/ahmadrahahleh91/permissionx-ios/0.2.0-alpha01/permissionx-ios-0.2.0-alpha01.pom) | Kotlin/Native adapters to Apple permission APIs | iOS |
| [`permissionx-compose`](https://gitlab.com/api/v4/projects/89599810/packages/maven/io/github/ahmadrahahleh91/permissionx-compose/0.2.0-alpha01/permissionx-compose-0.2.0-alpha01.pom) | Compose state and request coordination | Android, iOS |
| [`permissionx-material3`](https://gitlab.com/api/v4/projects/89599810/packages/maven/io/github/ahmadrahahleh91/permissionx-material3/0.2.0-alpha01/permissionx-material3-0.2.0-alpha01.pom) | Localized rationale and recovery dialogs | Android, iOS |
| [`permissionx-testing`](https://gitlab.com/api/v4/projects/89599810/packages/maven/io/github/ahmadrahahleh91/permissionx-testing/0.2.0-alpha01/permissionx-testing-0.2.0-alpha01.pom) | Test managers, fixtures and assertions | Android, iOS, JVM |
| [`permissionx-compose-testing`](https://gitlab.com/api/v4/projects/89599810/packages/maven/io/github/ahmadrahahleh91/permissionx-compose-testing/0.2.0-alpha01/permissionx-compose-testing-0.2.0-alpha01.pom) | Compose preview manager | Android, iOS |

<a name="platform-coverage"></a>

## 📱 Platform coverage

- **Android** uses SDK-aware permission mappings and handles settings recovery.
- **iOS** supports camera, microphone, photos and video, contacts, notifications and foreground location. OS disclosures and authorization can differ from Android. Limited access has its own status.
- Requests unsupported by the active platform return an unavailable result. See the [migration notes](docs/KMP-MIGRATION.md) for the list and the [device checklist](docs/DEVICE-TEST-CHECKLIST.md) for native testing.

<a name="testing"></a>

## 🧪 Testing

Use `permissionx-testing` for deterministic outcomes in shared logic tests. Add `permissionx-compose-testing` to the relevant preview or test source set to simulate a state in Compose without showing a native dialog.

```kotlin
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.composetesting.PreviewPermissionStatus
import io.github.ahmadrahahleh91.permissionx.composetesting.previewPermissionManager

fun grantedCameraPreview() = previewPermissionManager(
    PreviewPermissionStatus(Permission.Camera, PermissionStatus.Granted),
)
```

Use the [testing guide](docs/testing.md) for simulated outcomes and the [device checklist](docs/DEVICE-TEST-CHECKLIST.md) to verify native prompt, Settings and lifecycle behavior.

<a name="catalog"></a>

## ▶️ Catalog

Use JDK 21 and Android SDK 37. For iOS, run [PermissionXCatalog.xcodeproj](samples/catalog/iosApp/PermissionXCatalog.xcodeproj) with Xcode on an iOS 16+ Apple Silicon simulator or signed device.

```bash
./gradlew :permissionx-core:jvmTest :samples:catalog:assembleDebug
```

<a name="license-and-releases"></a>

## 📚 License and releases

[Getting started](docs/getting-started.md) · [Permission matrix](docs/permission-matrix.md) · [Customization](docs/customization.md) · [Architecture](docs/architecture.md)

[Apache-2.0](LICENSE) · [Publishing guide](PUBLISHING.md) · [Changelog](CHANGELOG.md)
