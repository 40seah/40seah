// The drawing support every module's screen tests share, 40seah's and the zmanim app's (ADR 0061); nothing here ships.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    sourceSets {
        jvmMain.dependencies {
            api(project(":design"))
            api(libs.kotlin.test.junit)
            api(libs.kotlinx.coroutines.test)
            // Skia's native library for this machine, so the tests can draw off screen.
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.core)
            // Presses and holds the phone's Back in an app on screen.
            implementation(libs.navigationevent.compose)
        }
    }
}
