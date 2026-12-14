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

    signingConfigs {
        // A fixed, public debug key so every CI build signs the same way and a debug APK
        // installs over the last one. It guards nothing; release keys stay off this repo.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        // A CI debug build shows its run and commit after the version, such as 0.1.0+57.3c749bb, so a tester can
        // tell builds apart. Release names stay plain, so a store or F-Droid build of one commit matches CI's.
        debug {
            versionNameSuffix =
                providers
                    .environmentVariable("GITHUB_RUN_NUMBER")
                    .zip(providers.environmentVariable("GITHUB_SHA")) { run, sha -> "+$run.${sha.take(7)}" }
                    .orNull
        }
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
        // `check` already runs lint on the debug build; a second pass inside the release build finds nothing new.
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(project(":ui"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.activity.compose)
    // Installs the baseline profile (src/main/baseline-prof.txt) on phones whose store does not, such as F-Droid.
    implementation(libs.androidx.profileinstaller)
}

licensee {
    allow("Apache-2.0")
    allow("MIT")
    allow("BSD-2-Clause")
    allow("BSD-3-Clause")
    // KosherKotlin (zmanim), LGPL-2.1, compatible with GPL-3.0. Its POM gives only this URL for the license,
    // which licensee cannot map to an SPDX ID (ADR 0004).
    allowUrl("https://github.com/kdroidFilter/KosherKotlin/blob/master/LICENSE") {
        because("LGPL-2.1, compatible with GPL-3.0")
    }
}
