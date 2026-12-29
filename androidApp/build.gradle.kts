// 40seah for Android. Android Gradle Plugin 9 compiles Kotlin itself ("built-in Kotlin"), so no Kotlin plugin is
// applied here. What every Android app of the project needs is in the root build file.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.licensee)
}

android {
    namespace = "app.fortyseah.android"
    // compileSdk, minSdk and targetSdk come from the android block in settings.gradle.kts.

    defaultConfig {
        applicationId = "app.fortyseah"
        versionCode = 6
        versionName = "0.1.5"
    }
}

dependencies {
    implementation(project(":ui"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.activity.compose)
    // The camera that reads the code on the other phone: its device, its coming and going, and its picture in Compose.
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.compose)
    // Installs the baseline profile (gradle/baseline) on phones whose store does not, such as F-Droid.
    implementation(libs.androidx.profileinstaller)
    androidTestImplementation(project(":testkit"))
}
