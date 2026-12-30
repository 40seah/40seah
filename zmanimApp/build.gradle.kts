// The zmanim app, "Zmanim & Jewish Calendar", for Android (ADR 0132). What every Android app of the project needs is in
// the root build file.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.licensee)
}

android {
    namespace = "app.fortyseah.zmanim.android"

    defaultConfig {
        applicationId = "app.fortyseah.zmanim"
        versionCode = 1
        versionName = "1.0.0"
    }
}

dependencies {
    implementation(project(":luach-ui"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.remoteviews)
    // Installs the baseline profile (gradle/baseline) on phones whose store does not, such as F-Droid.
    implementation(libs.androidx.profileinstaller)
}
