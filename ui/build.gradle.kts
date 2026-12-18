import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "app.fortyseah.ui"
    }

    // The iOS app links this module as one static framework named Shared.
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":data"))
            // The shared screens and, through them, the design pieces and Compose.
            api(project(":zmanim-ui"))
            // Debug mode and bug reports, which 40seah fills with its own sections.
            api(project(":diagnostics"))
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        jvmTest.dependencies {
            // Tests press the phone's Back through the library the design pieces listen to.
            implementation(libs.navigationevent.compose)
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

// The tests that read the project's own files (SourceScan's users) see every module's code, text, the helper list,
// the presets' source tables, each app's manifest and resources, and CI's workflow; a change to any reruns them.
tasks.named<Test>("jvmTest") {
    val read =
        listOf(
            "**/*.kt",
            "**/*.kts",
            "**/composeResources/**/*.xml",
            "docs/HELPERS.md",
            "docs/presets/**",
            "*/src/main/AndroidManifest.xml",
            "*/src/main/res/**",
            "*/src/androidMain/res/**",
        )
    // CiTriggerTest checks that CI runs these tests for each doc on the list, reading the list and CI's workflow.
    systemProperty("fortyseah.read", read.joinToString(","))
    inputs
        .files(
            fileTree(rootDir) {
                include(read)
                exclude("**/build/**", ".*/**")
            },
            rootDir.resolve(".github/workflows/ci.yml"),
        )
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("allSources")
}
