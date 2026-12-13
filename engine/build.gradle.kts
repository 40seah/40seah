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
            // Dates and instants are part of the engine's public API.
            api(libs.kotlinx.datetime)
            implementation(libs.kosherkotlin)
        }
        commonTest {
            // The fixtures every module's tests share (TestPlaces, TestClock), compiled into each one's tests.
            kotlin.srcDir(rootProject.file("test-fixtures/kotlin"))
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
        jvmTest.dependencies {
            // Reference implementation for the KosherKotlin comparison suite; never shipped.
            implementation(libs.kosherjava)
            // Parses the golden fixtures in jvmTest/resources/fixtures; never shipped.
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

// The KosherJava comparison runs in full when FORTYSEAH_ORACLE=full (CI nightly and on zmanim changes), and as a
// sample otherwise. The value is a test input, so the build cache keeps the two results apart.
tasks.withType<Test>().configureEach {
    systemProperty("fortyseah.oracle", providers.environmentVariable("FORTYSEAH_ORACLE").getOrElse("sample"))
}
