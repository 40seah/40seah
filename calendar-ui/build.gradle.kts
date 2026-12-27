// The month calendar, with its holidays and its settings: shared by 40seah and the zmanim app (ADRs 0039, 0112).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "app.fortyseah.calendar.ui"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":design"))
            // How the calendar is shown, kept on the phone.
            api(project(":store"))
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.calendar.ui.res"
    // 40seah's search in Settings finds the calendar by this text too.
    publicResClass = true
}
