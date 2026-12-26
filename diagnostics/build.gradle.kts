// Report a problem by email (ADR 0095), and for testers debug mode, its log on the phone and a full report they save
// and send, to which each app built on this base adds its own sections (ADR 0049).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "app.fortyseah.diagnostics"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":design"))
            implementation(libs.kotlinx.io.core)
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.diagnostics.res"
    // An app names the report's card by this text.
    publicResClass = true
}
