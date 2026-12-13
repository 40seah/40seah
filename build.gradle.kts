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

// The fixtures every module's tests share (TestPlaces, TestClock) are written once and compiled into each Kotlin
// Multiplatform module's tests (ADR 0024).
subprojects {
    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        configure<org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension> {
            sourceSets.named("commonTest") { kotlin.srcDir(rootProject.file("test-fixtures/kotlin")) }
        }
    }
}

// The check to run before every push (the pre-push hook in .githooks runs it): style and every test that runs on
// the JVM. With a warm Gradle daemon it takes seconds, and only for the modules that changed. CI adds the slower
// checks: Android lint, the license check, the app builds and the iOS tests.
tasks.register("quick") {
    group = "verification"
    description = "Style and JVM tests: the fast check before a push."
    dependsOn(allprojects.map { "${it.path.trimEnd(':')}:ktlintCheck" })
    dependsOn(":engine:jvmTest", ":data:jvmTest", ":location:jvmTest", ":ui:jvmTest", ":tools:placelist:test")
    dependsOn(":data:verifyCommonMainFortyseahDatabaseMigration")
}
