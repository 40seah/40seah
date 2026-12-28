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

    // The checks that read the project's own files are a test run of their own, jvmChecksTest: any file reruns them, but
    // a change to the zmanim app alone does not draw 40seah's screens again.
    jvm {
        val checks = "app.fortyseah.ui.checks.*"
        testRuns["test"].filter { excludeTestsMatching(checks) }
        testRuns.create("checks") {
            setExecutionSourceFrom(compilations.getByName("test"))
            filter { includeTestsMatching(checks) }
        }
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
            api(project(":calendar-ui"))
            api(project(":zmanim-ui"))
            // Debug mode and bug reports, which 40seah fills with its own sections.
            api(project(":diagnostics"))
            // An app's frame: its back stack, how its pages move, its clock, What's new, Settings' frame, the languages.
            api(project(":shell"))
            implementation(libs.kotlinx.coroutines.core)
            // A countdown pauses while Back is held (ADR 0065).
            implementation(libs.navigationevent.compose)
        }
        jvmTest.dependencies {
            // Reads the QR code back from the drawn page.
            implementation(libs.zxing.core)
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.ui.res"
    publicResClass = false
}

// AppMark draws the layers of Android's launcher icon, so the app shows the icon the phone does (ADR 0134).
tasks.named<Sync>("aliasLanguageResources") {
    from(rootDir.resolve("androidApp/src/main/res/drawable")) {
        include("ic_launcher_background.xml", "ic_launcher_foreground.xml")
        into("drawable")
    }
}

// Most of its time is drawing screens on one thread. Four processes take about 3 GB in all, and Gradle runs fewer on a
// machine with fewer processors.
tasks.named<Test>("jvmTest") { maxParallelForks = 4 }

tasks.named("quick") { dependsOn("jvmChecksTest") }

// The checks (SourceScan's users) see every module's code and text, the docs below, each app's manifest, resources,
// changelogs and versions, and CI's workflow; a change to any reruns them.
tasks.named<Test>("jvmChecksTest") {
    val read =
        listOf(
            "**/*.kt",
            "**/*.kts",
            "**/composeResources/**/*.xml",
            "**/*.sq",
            "**/*.sqm",
            "CHANGELOG*.md",
            "zmanimApp/CHANGELOG*.md",
            "docs/HELPERS.md",
            "docs/presets/**",
            "docs/rules/yiddish.md",
            "*/src/main/AndroidManifest.xml",
            "*/src/main/res/**",
            "*/src/androidMain/res/**",
            "iosApp/project.yml",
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

// Writes docs/presets/<preset>.md from the table in docs/presets/presets.md; PresetDocsTest fails until they match.
tasks.register<JavaExec>("presetDocs") {
    group = "documentation"
    val test = kotlin.jvm().compilations.getByName("test")
    classpath(test.output.allOutputs, test.runtimeDependencyFiles)
    mainClass = "app.fortyseah.ui.checks.PresetDocsKt"
}
