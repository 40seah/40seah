// Android Gradle Plugin 9 compiles Kotlin itself ("built-in Kotlin"), so no Kotlin plugin is applied here.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.licensee)
}

android {
    namespace = "app.fortyseah.android"
    // compileSdk, minSdk and targetSdk come from the android block in settings.gradle.kts.

    defaultConfig {
        applicationId = "app.fortyseah"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            // R8 shrinks and obfuscates the release build. No signing config: release keys stay off this repo.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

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
    }
}

dependencies {
    implementation(project(":ui"))
    implementation(libs.androidx.activity.compose)
}

licensee {
    allow("Apache-2.0")
    allow("MIT")
    allow("BSD-2-Clause")
    allow("BSD-3-Clause")
    // Zmanim library. LGPL-2.1 is compatible with this app's GPL-3.0; its POM names the license in a form
    // licensee does not map to an SPDX ID, so it is allowed by name (ADR 0004).
    allowDependency("io.github.kdroidfilter", "kosherkotlin-android", libs.versions.kosherkotlin.get()) {
        because("LGPL-2.1, compatible with GPL-3.0")
    }
}
