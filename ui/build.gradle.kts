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
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest {
            // The fixtures every module's tests share (TestPlaces, TestClock), compiled into each one's tests.
            kotlin.srcDir(rootProject.file("test-fixtures/kotlin"))
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
        jvmTest.dependencies {
            // Skia's native library for this machine, so screenshot tests can draw off screen.
            implementation(compose.desktop.currentOs)
        }
    }
}

// Android names Hebrew and Yiddish by their old codes (iw, ji), while the JVM and iOS use he and yi. The text is
// written once, in values-he and values-yi, and the build adds a copy under each old code.
val composeResourcesWithAliases = layout.buildDirectory.dir("generated/composeResourcesWithAliases")
val aliasLanguages =
    tasks.register<Sync>("aliasLanguageResources") {
        from("src/commonMain/composeResources")
        from("src/commonMain/composeResources/values-he") { into("values-iw") }
        from("src/commonMain/composeResources/values-yi") { into("values-ji") }
        into(composeResourcesWithAliases)
    }

compose.resources {
    packageOfResClass = "app.fortyseah.ui.res"
    publicResClass = false
    generateResClass = always
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = aliasLanguages.map { composeResourcesWithAliases.get() },
    )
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
