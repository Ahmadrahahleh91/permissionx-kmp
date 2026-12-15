import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(17)
    android {
        namespace = "io.github.ahmadrahahleh91.permissionx.catalog.shared"
        compileSdk = 37
        minSdk = 23
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        commonMain.dependencies {
            implementation(project(":permissionx-compose"))
            implementation(project(":permissionx-material3"))
            implementation(libs.compose.runtime.mpp)
            implementation(libs.compose.foundation.mpp)
            implementation(libs.compose.ui.mpp)
            implementation(libs.compose.material3.mpp)
            implementation(libs.jetbrains.navigation3.ui)
        }
        commonTest.dependencies { implementation(kotlin("test")) }
    }

    // Xcode's Embed Frameworks phase calls embedAndSignAppleFrameworkForXcode.
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "PermissionXCatalogShared"
            isStatic = true
        }
    }
}
