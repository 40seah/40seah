// Places, and the city list's file and search: shared by 40seah and the zmanim app, so no niddah rule goes here (ADR 0107).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    android {
        namespace = "app.fortyseah.places"
    }

    sourceSets {
        commonMain.dependencies {
            // Time zones, dates and instants are part of the module's public API.
            api(libs.kotlinx.datetime)
        }
    }
}
