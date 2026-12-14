plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm()

    android {
        namespace = "app.fortyseah.engine"
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // Places, dates and zmanim are part of the engine's public API.
            api(project(":zmanim"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            // Parses the golden fixtures in jvmTest/resources/fixtures; never shipped.
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
