// The design system and the date and time text: shared by 40seah and the zmanim app (ADR 0039).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvm()

    android {
        namespace = "app.fortyseah.design"
        // Packs the on-screen text (composeResources) into the Android app.
        androidResources {
            enable = true
        }
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // Hebrew dates, for the date text and the date picker.
            api(project(":zmanim"))
            // Every screen is built on these through the shared pieces, so they come with the module.
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui)
            api(libs.compose.material3)
            api(libs.compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.design.res"
    // The modules built on this one show its text too, such as Cancel and the weekdays.
    publicResClass = true
}
