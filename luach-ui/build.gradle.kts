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

tasks.named("jvmTest") {
    // Not while 40seah's screens are drawn: together they come close to all the memory a worktree's container has.
    mustRunAfter(":ui:jvmTest")
    // LuachPaletteTest reads the colors, and TourTest the widgets' pictures, that the phone takes from the app's files.
    inputs
        .files(
            fileTree(rootDir.resolve("zmanimApp/src/main/res")) {
                include("values*/colors.xml", "drawable-nodpi/widget_*_preview.webp")
            },
        )
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("phoneResources")
}

compose.resources {
    packageOfResClass = "app.fortyseah.luach.ui.res"
    publicResClass = false
}
