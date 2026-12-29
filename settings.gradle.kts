rootProject.name = "fortyseah"

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

// The Android settings plugin sets SDK levels once for every Android module (app and shared libraries).
// Its version must match `agp` in gradle/libs.versions.toml (settings scripts cannot read the catalog).
plugins {
    id("com.android.settings") version "9.5.3"
}

android {
    // Compose 1.13 needs compile SDK 37.1 or later (API level 37 with a minor release).
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 2
            }
    }
    // Android 8.0: java.time is built in, and Compose Multiplatform needs at least 24.
    minSdk {
        version = release(26)
    }
    targetSdk {
        version = release(37)
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

include(":places")
include(":zmanim")
include(":store")
include(":engine")
include(":data")
include(":testing")
include(":testkit")
include(":screenkit")
include(":design")
include(":calendar-ui")
include(":zmanim-ui")
include(":diagnostics")
include(":shell")
include(":ui")
include(":luach-ui")
include(":androidApp")
include(":zmanimApp")
include(":desktopApp")
include(":tools:placelist")
