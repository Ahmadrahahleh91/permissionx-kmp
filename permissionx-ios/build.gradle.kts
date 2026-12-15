import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)
}
kotlin {
    jvmToolchain(17)
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        commonMain.dependencies { api(project(":permissionx-core")) }
    }
}

mavenPublishing {
    pom {
        name.set("PermissionX: ${project.name}")
        description.set("Kotlin/Native adapter for Apple permission APIs.")
    }
}
