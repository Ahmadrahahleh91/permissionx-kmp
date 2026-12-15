plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}
android {
    namespace = "io.github.ahmadrahahleh91.permissionx.catalog"
    compileSdk = 37
    defaultConfig { applicationId = "io.github.ahmadrahahleh91.permissionx.catalog"; minSdk = 23; targetSdk = 37; versionCode = 1; versionName = "0.2.0-alpha01" }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    implementation(project(":samples:catalog:shared"))
    implementation(libs.androidx.activity.compose)
}
