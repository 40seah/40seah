plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    android {
        namespace = "app.fortyseah.engine"
    }

    sourceSets {
        commonMain.dependencies {
            // Places, dates and zmanim are part of the engine's public API.
            api(project(":zmanim"))
        }
        jvmTest.dependencies {
            // Parses the golden fixtures in jvmTest/resources/fixtures; never shipped.
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
