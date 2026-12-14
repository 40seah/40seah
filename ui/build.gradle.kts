plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvm()

    android {
        namespace = "app.fortyseah.ui"
        // Packs the on-screen text (composeResources) into the Android app.
        androidResources {
            enable = true
        }
    }

    // The iOS app links this module as one static framework named Shared.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":data"))
            // The shared screens and, through them, the design pieces and Compose.
            api(project(":zmanim-ui"))
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            // Skia's native library for this machine, so screenshot tests can draw off screen.
            implementation(compose.desktop.currentOs)
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.ui.res"
    publicResClass = false
}

// Screenshot tests write their images here; CI uploads them so each ring state can be looked at.
tasks.withType<Test>().configureEach {
    systemProperty("fortyseah.screenshots", layout.buildDirectory.dir("screenshots").get().asFile.absolutePath)
}

// UnusedImportsTest and HelpersDocTest read every module's sources and the helper list, so a change to any of them
// must rerun the tests.
tasks.named<Test>("jvmTest") {
    inputs
        .files(fileTree(rootDir) { include("**/*.kt", "**/*.kts", "docs/HELPERS.md").exclude("**/build/**", ".*/**") })
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("allSources")
}
