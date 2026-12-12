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
