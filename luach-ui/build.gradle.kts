// The screens of the zmanim app, "Zmanim & Jewish Calendar", on the modules it shares with 40seah (ADR 0132).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "app.fortyseah.luach.ui"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":calendar-ui"))
            api(project(":zmanim-ui"))
            api(project(":diagnostics"))
            api(project(":shell"))
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.luach.ui.res"
    publicResClass = false
}

// What's new reads each language's changelog from the Android app's folder, copied among the app's files (ADR 0073).
tasks.named<Sync>("aliasLanguageResources") {
    from(project(":zmanimApp").projectDir) {
        include("CHANGELOG*.md")
        into("files")
    }
}
