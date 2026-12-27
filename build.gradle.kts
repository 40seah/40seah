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

// The check before every push (the .githooks pre-push hook runs it): style and the JVM tests. CI adds lint, the
// license check, the app builds and the iOS tests. `./gradlew quick` also runs each module's own `quick`.
tasks.register("quick") {
    group = "verification"
    description = "Style and JVM tests: the fast check before a push."
    dependsOn(allprojects.map { "${it.path.trimEnd(':')}:ktlintCheck" })
    dependsOn(":tools:placelist:test", ":store:verifyCommonMainFortyseahDatabaseMigration")
}

val kotlinTest = libs.kotlin.test
val calculators = providers.gradleProperty("fortyseah.calculators").get().split(',')
subprojects {
    // Every Kotlin Multiplatform module builds for the desktop JVM and the iPhone. Its tests use kotlin.test and the
    // shared fixtures in :testkit (ADR 0024), and its JVM tests run in `quick`.
    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        val usesTestkit = path != ":testkit"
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
            // :testkit brings the store to every module's tests, and SQLDelight's plugin links iOS's SQLite only into the
            // module that has the plugin.
            targets
                .withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>()
                .configureEach {
                    binaries
                        .withType<org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable>()
                        .configureEach { linkerOpts("-lsqlite3") }
                }
            // Only the calculators use the engine's building blocks; other modules' tests may, to check its answers.
            val engineOnly = "app.fortyseah.zmanim.EngineOnly"
            if (path in calculators) {
                compilerOptions { optIn.add(engineOnly) }
            } else {
                sourceSets.matching { it.name.endsWith("Test") }.configureEach { languageSettings.optIn(engineOnly) }
            }
            sourceSets.named("commonTest") {
                dependencies {
                    implementation(kotlinTest)
                    if (usesTestkit) implementation(project(":testkit"))
                }
            }
        }

        // Android names Hebrew and Yiddish by their old codes (iw, ji), while the JVM and iOS use he and yi. Each
        // module with text gets values-he and values-yi copied under each old code, and may add files (ui does).
        pluginManager.withPlugin("org.jetbrains.compose") {
            val texts = layout.projectDirectory.dir("src/commonMain/composeResources")
            if (texts.asFile.isDirectory) {
                val withAliases = layout.buildDirectory.dir("generated/composeResourcesWithAliases")
                val aliasLanguages =
                    tasks.register<Sync>("aliasLanguageResources") {
                        from(texts)
                        from(texts.dir("values-he")) { into("values-iw") }
                        from(texts.dir("values-yi")) { into("values-ji") }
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
            }
        }
    }
}
