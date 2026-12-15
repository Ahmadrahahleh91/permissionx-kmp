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
        namespace = "io.github.ahmadrahahleh91.permissionx.material3"
        compileSdk = 37
        minSdk = 23
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        commonMain.dependencies {
            api(project(":permissionx-compose"))
            api(libs.compose.material3.mpp)
            implementation(libs.compose.foundation.mpp)
            implementation(libs.compose.ui.mpp)
            implementation("org.jetbrains.compose.components:components-resources:${libs.versions.compose.multiplatform.get()}")
        }
    }
}
compose.resources { packageOfResClass = "io.github.ahmadrahahleh91.permissionx.material3.resources" }
mavenPublishing {
    pom {
        name.set("PermissionX: ${project.name}")
        description.set("Material 3 permission rationale and settings recovery UI.")
    }
}
