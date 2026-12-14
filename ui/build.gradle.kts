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
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        jvmTest.dependencies {
            // Skia's native library for this machine, so screenshot tests can draw off screen.
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.ui.test)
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

// The website's showcase clips (ShowcaseClips), drawn frame by frame into build/clips only when asked for.
tasks.register<Test>("recordClips") {
    group = "documentation"
    description = "Draws the website's showcase clips frame by frame into build/clips."
    // From the compilation, not the jvmTest task, so recording does not run the whole test suite first.
    val tests = kotlin.jvm().compilations.getByName("test")
    testClassesDirs = tests.output.classesDirs
    classpath = tests.output.allOutputs + tests.runtimeDependencyFiles!!
    filter.includeTestsMatching("app.fortyseah.ui.ShowcaseClips")
    systemProperty("fortyseah.clips", layout.buildDirectory.dir("clips").get().asFile.absolutePath)
    doNotTrackState("The clips are drawn fresh each run")
}

// The tests that read the project's own sources (SourceScan's users) see every module's code, text and the helper
// list, so a change to any of them, comments included, must rerun them.
tasks.named<Test>("jvmTest") {
    filter.excludeTestsMatching("app.fortyseah.ui.ShowcaseClips")
    inputs
        .files(
            fileTree(rootDir) {
                include("**/*.kt", "**/*.kts", "**/composeResources/**/*.xml", "docs/HELPERS.md")
                exclude("**/build/**", ".*/**")
            },
        )
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("allSources")
}
