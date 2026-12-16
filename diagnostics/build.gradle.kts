// Bug reports for testers: debug mode, its log on the phone, and a report the tester emails. Shared by every app
// built on this base, which adds its own sections to the report (ADR 0049).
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
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.io.core)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core)
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.diagnostics.res"
    // An app names the report's card by this text.
    publicResClass = true
}
