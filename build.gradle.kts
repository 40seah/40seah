plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.licensee) apply false
    alias(libs.plugins.ktlint)
}

// Style check on every module's Kotlin and Gradle Kotlin files; runs as part of `check`.
val ktlintVersion = libs.versions.ktlint.cli.get()
allprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set(ktlintVersion)
        // SQLDelight writes Kotlin into build/generated; only hand-written code is checked.
        filter {
            exclude { it.file.path.contains("${java.io.File.separator}generated${java.io.File.separator}") }
        }
    }
}

// Style and the JVM tests, with each module's own `quick`. `docker/dev.sh ci`, for before a push, adds lint, the license
// check and the app builds.
tasks.register("quick") {
    group = "verification"
    description = "Style and JVM tests: the fast check."
    dependsOn(allprojects.map { "${it.path.trimEnd(':')}:ktlintCheck" })
    dependsOn(":tools:placelist:test", ":store:verifyCommonMainFortyseahDatabaseMigration")
}

val kotlinTest = libs.kotlin.test

// Tests that need an Android phone share `PhoneTest`, a folder of :testing's that each compiles for itself: :testing has
// no Android build of its own.
val phoneTests = rootDir.resolve("testing/src/phoneTest/kotlin")
val phoneTestRunner = "androidx.test.runner.AndroidJUnitRunner"
val phoneTestLibraries = listOf(libs.kotlin.test.junit, libs.androidx.test.runner)

// What's new reads each language's changelog, copied from the app's folder among its files (ADR 0073).
val changelogFolders = mapOf(":ui" to rootDir, ":luach-ui" to rootDir.resolve("zmanimApp"))
val calculators = providers.gradleProperty("fortyseah.calculators").get().split(',')

// Android names Hebrew and Yiddish by their old codes, while the JVM and iOS use he and yi. What is written in either is
// copied under its old code too.
val oldLanguageCodes = mapOf("he" to "iw", "yi" to "ji")

/** Such a copy of an app's own resources, as Android's build takes one. */
abstract class AliasLanguages : Sync() {
    @get:OutputDirectory
    abstract val folder: DirectoryProperty
}

subprojects {
    // Every Kotlin Multiplatform module builds for the desktop JVM and the iPhone. Its tests use kotlin.test and the
    // shared fixtures in :testing (ADR 0159), and its JVM tests run in `quick`.
    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        val usesFixtures = path != ":testing"
        tasks.register("quick") {
            group = "verification"
            description = "This module's JVM tests, for the project's quick check."
            dependsOn("jvmTest")
        }
        // The plugin never caches simulator test runs, so every macOS run repeated every module's tests. An unchanged
        // test binary on the same runner image (its Xcode and simulators) gives the same results.
        tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest>().configureEach {
            inputs.property("runnerImage", providers.environmentVariable("ImageVersion").orElse("local"))
            outputs.cacheIf { true }
        }
        configure<org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension> {
            // The desktop JVM and Android share java.*, so code for both is written once, in javaMain.
            @OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)
            applyDefaultHierarchyTemplate {
                common {
                    group("java") {
                        withJvm()
                        withCompilations { it.target.name == "android" }
                    }
                }
            }
            jvm()
            iosArm64()
            iosSimulatorArm64()
            // Only the calculators use each other's building blocks; other modules' tests may, to check their answers.
            val engineOnly = "app.fortyseah.zmanim.EngineOnly"
            if (path in calculators) {
                compilerOptions { optIn.add(engineOnly) }
            } else {
                sourceSets.matching { it.name.endsWith("Test") }.configureEach { languageSettings.optIn(engineOnly) }
            }
            sourceSets.named("commonTest") {
                dependencies {
                    implementation(kotlinTest)
                    if (usesFixtures) implementation(project(":testing"))
                }
            }
        }

        // The multiplatform Android plugin has no lint of its own; an app's lint reads what this one finds.
        pluginManager.withPlugin("com.android.kotlin.multiplatform.library") {
            apply(plugin = "com.android.lint")
            if (file("src/androidDeviceTest").isDirectory) {
                configure<org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension> {
                    targets
                        .withType<com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget>()
                        .configureEach { withDeviceTest { instrumentationRunner = phoneTestRunner } }
                    sourceSets.named("androidDeviceTest") {
                        kotlin.srcDir(phoneTests)
                        dependencies {
                            implementation(project(":testing"))
                            phoneTestLibraries.forEach { implementation(it) }
                        }
                    }
                }
            }
        }

        // Each module with text gets values-he and values-yi copied under each old code, and an app's own its changelogs.
        pluginManager.withPlugin("org.jetbrains.compose") {
            val texts = layout.projectDirectory.dir("src/commonMain/composeResources")
            if (texts.asFile.isDirectory) {
                val changelogs = changelogFolders[path]
                val withAliases = layout.buildDirectory.dir("generated/composeResourcesWithAliases")
                val aliasLanguages =
                    tasks.register<Sync>("aliasLanguageResources") {
                        from(texts)
                        oldLanguageCodes.forEach { (language, old) ->
                            from(texts.dir("values-$language")) { into("values-$old") }
                        }
                        // Mekoros is written in English and Hebrew alone, so Yiddish gets the Hebrew (ADR 0158).
                        listOf("values-yi", "values-ji").forEach { yiddish ->
                            from(texts.file("values-he/mekoros.xml")) { into(yiddish) }
                        }
                        changelogs?.let { folder ->
                            from(folder) {
                                include("CHANGELOG*.md")
                                into("files")
                            }
                        }
                        into(withAliases)
                    }
                configure<org.jetbrains.compose.ComposeExtension> {
                    extensions.configure<org.jetbrains.compose.resources.ResourcesExtension> {
                        generateResClass = always
                        customDirectory("commonMain", aliasLanguages.map { withAliases.get() })
                    }
                }
                // Packs the module's text and files (composeResources) into the Android app. A module with screens draws
                // them in its JVM tests with :screenkit (ADR 0061).
                configure<org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension> {
                    targets
                        .withType<com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget>()
                        .configureEach { androidResources { enable = true } }
                    sourceSets.named("jvmTest") { dependencies { implementation(project(":screenkit")) } }
                }
                // An app's screen tests spend most of their time drawing on one thread. Four processes take about 3 GB
                // in all, and Gradle runs fewer on a machine with fewer processors.
                if (changelogs != null) {
                    tasks.withType<Test>().named { it == "jvmTest" }.configureEach { maxParallelForks = 4 }
                }
            }
        }
    }

    // What each Android app needs; its name, version and modules are in its own build file.
    pluginManager.withPlugin("com.android.application") {
        configure<com.android.build.api.dsl.ApplicationExtension> {
            signingConfigs {
                // A fixed, public debug key, one for both apps, so every CI build signs the same way and a debug APK
                // installs over the last one. It guards nothing; release keys stay off this repo.
                getByName("debug") {
                    storeFile = rootProject.file("androidApp/debug.keystore")
                    storePassword = "android"
                    keyAlias = "androiddebugkey"
                    keyPassword = "android"
                }
            }

            buildTypes {
                release {
                    // R8 shrinks and obfuscates the release build. No signing config: release keys stay off this repo.
                    isMinifyEnabled = true
                    isShrinkResources = true
                    proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
                }
            }

            // Its tests on a phone (`docker/dev.sh devicetest`), with what every module's share.
            defaultConfig.testInstrumentationRunner = phoneTestRunner
            sourceSets.named("androidTest") { kotlin.directories.add(phoneTests.path) }

            // What Android compiles ahead of time on install, the same for both apps.
            sourceSets.named("main") { baselineProfiles.directories.add(rootDir.resolve("gradle/baseline").path) }

            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }

            buildFeatures {
                compose = true
            }

            lint {
                warningsAsErrors = false
                abortOnError = true
                // The Android code of the modules under this one too.
                checkDependencies = true
                // `check` already runs lint on the debug build; a second pass in the release build finds nothing new.
                checkReleaseBuilds = false
            }
        }

        dependencies {
            phoneTestLibraries.forEach { "androidTestImplementation"(it) }
            "androidTestImplementation"(project(":testing"))
        }

        // What the phone itself reads of an app in Hebrew and Yiddish, such as the names of its widgets.
        if (file("src/main/res/values-he").isDirectory) {
            val aliasLanguages =
                tasks.register<AliasLanguages>("aliasAndroidLanguages") {
                    oldLanguageCodes.forEach { (language, old) ->
                        from("src/main/res/values-$language") { into("values-$old") }
                        from("src/main/res/drawable-$language-nodpi") { into("drawable-$old-nodpi") }
                    }
                    into(folder)
                }
            configure<com.android.build.api.variant.ApplicationAndroidComponentsExtension> {
                onVariants { it.sources.res?.addGeneratedSourceDirectory(aliasLanguages, AliasLanguages::folder) }
            }
        }

        // CI's debug builds are named for their pull request and run (0.1.0+pr71.57), or before one exists for their
        // run and commit (0.1.0+57.3c749bb); set lazily, so a new run keeps CI's configuration cache.
        configure<com.android.build.api.variant.ApplicationAndroidComponentsExtension> {
            onVariants(selector().withBuildType("debug")) { variant ->
                val run = providers.environmentVariable("GITHUB_RUN_NUMBER")
                val pr = providers.environmentVariable("FORTYSEAH_PR").filter { it.isNotEmpty() }
                val commit =
                    run.zip(providers.environmentVariable("GITHUB_SHA")) { number, sha ->
                        "+$number.${sha.take(7)}"
                    }
                val ciBuild = pr.zip(run) { number, runNumber -> "+pr$number.$runNumber" }.orElse(commit)
                variant.outputs.forEach { output ->
                    val version = output.versionName.get()
                    output.versionName.set(ciBuild.map { version + it }.orElse(version))
                }
            }
        }
    }

    pluginManager.withPlugin("app.cash.licensee") {
        configure<app.cash.licensee.LicenseeExtension> {
            allow("Apache-2.0")
            allow("MIT")
            allow("BSD-2-Clause")
            allow("BSD-3-Clause")
            // KosherKotlin (zmanim), LGPL-2.1, compatible with GPL-3.0. Its POM gives only this URL for the license,
            // which licensee cannot map to an SPDX ID (ADR 0004).
            allowUrl("https://github.com/kdroidFilter/KosherKotlin/blob/master/LICENSE") {
                because("LGPL-2.1, compatible with GPL-3.0")
            }
            // limudim's (zmanim) is on the list above, but licensee does not know this address of it.
            allowUrl("https://opensource.org/license/bsd-2-clause") { because("BSD-2-Clause") }
        }
    }
}
