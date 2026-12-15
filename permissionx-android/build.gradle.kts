plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)
}
android {
    namespace = "io.github.ahmadrahahleh91.permissionx.android"
    compileSdk = 37
    defaultConfig { minSdk = 23; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    api(project(":permissionx-core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test.junit5)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
tasks.withType<Test>().configureEach { useJUnitPlatform() }
mavenPublishing {
    pom {
        name.set("PermissionX: ${project.name}")
        description.set("Android permission checks, SDK resolution and settings navigation.")
    }
}
