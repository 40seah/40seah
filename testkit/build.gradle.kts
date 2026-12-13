// The fixtures every module's tests share, written once (ADR 0024). Only tests depend on it, so nothing here ships.
// It has the targets that run tests: the desktop JVM and the iPhone simulator and device. No module has Android
// host tests.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":data"))
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)
        }
        jvmMain.dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}
