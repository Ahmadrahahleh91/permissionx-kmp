import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)
}
kotlin {
    jvmToolchain(17)
    android {
        namespace = "io.github.ahmadrahahleh91.permissionx.compose"
        compileSdk = 37
        minSdk = 23
        withHostTestBuilder {}
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        commonMain.dependencies {
            api(project(":permissionx-core"))
            api(libs.compose.runtime.mpp)
            implementation(libs.compose.runtime.saveable.mpp)
        }
        androidMain.dependencies {
            api(project(":permissionx-android"))
            implementation(libs.compose.ui.mpp)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.lifecycle.runtime.ktx)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
        }
        iosMain.dependencies { implementation(project(":permissionx-ios")) }
        getByName("androidHostTest") {
            dependencies {
                implementation(kotlin("test-junit"))
            }
        }
    }
}

mavenPublishing {
    pom {
        name.set("PermissionX: ${project.name}")
        description.set("Compose Multiplatform permission state and request coordination.")
    }
}
