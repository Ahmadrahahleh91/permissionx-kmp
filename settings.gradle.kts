pluginManagement {
    includeBuild("build-logic/convention")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "permissionx-kmp"

include(":permissionx-core")

include(":permissionx-android")

include(":permissionx-compose")

include(":permissionx-compose-testing")

include(":permissionx-material3")

include(":permissionx-testing")

include(":samples:catalog")

include(":permissionx-ios")
include(":samples:catalog:shared")
