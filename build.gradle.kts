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

// Every Kotlin Multiplatform module's tests use the shared fixtures in :testkit (ADR 0024).
subprojects {
    if (path != ":testkit") {
        pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
            configure<org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension> {
                sourceSets.named("commonTest") { dependencies { implementation(project(":testkit")) } }
            }
        }
    }
}

// Android names Hebrew and Yiddish by their old codes (iw, ji), while the JVM and iOS use he and yi. The text is
// written once, in values-he and values-yi, and each module with text gets a copy under each old code.
subprojects {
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
        }
    }
}

// The check before every push (the .githooks pre-push hook runs it): style and the JVM tests. CI adds lint, the
// license check, the app builds and the iOS tests.
tasks.register("quick") {
    group = "verification"
    description = "Style and JVM tests: the fast check before a push."
    dependsOn(allprojects.map { "${it.path.trimEnd(':')}:ktlintCheck" })
    dependsOn(":zmanim:jvmTest", ":engine:jvmTest", ":data:jvmTest", ":zmanim-ui:jvmTest", ":ui:jvmTest")
    dependsOn(":tools:placelist:test")
    dependsOn(":data:verifyCommonMainFortyseahDatabaseMigration")
}
