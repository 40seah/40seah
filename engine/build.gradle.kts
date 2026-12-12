plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm()

    android {
        namespace = "app.fortyseah.engine"
        // Run the common tests on the Android JVM too.
        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // Dates and instants are part of the engine's public API.
            api(libs.kotlinx.datetime)
            implementation(libs.kosherkotlin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            // Reference implementation for the KosherKotlin comparison suite; never shipped.
            implementation(libs.kosherjava)
            // Parses the golden fixtures in jvmTest/resources/fixtures; never shipped.
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
