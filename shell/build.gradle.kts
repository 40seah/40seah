// What every app on this base needs apart from its features: its back stack and how its pages move, its clock, What's
// new, Settings' frame and search, the language card, its version; shared by 40seah and the zmanim app (ADR 0115).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "app.fortyseah.shell"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":design"))
            implementation(libs.kotlinx.coroutines.core)
            // What pageMotion hands Navigation 3's NavDisplay, which an app draws its back stack with (ADR 0099).
            implementation(libs.navigation3.ui)
            implementation(libs.navigationevent.compose)
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.shell.res"
    // An app names What's new by this text where it offers it again.
    publicResClass = true
}
