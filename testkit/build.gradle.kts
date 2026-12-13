// The fixtures every module's tests share, written once (ADR 0024). Only tests depend on it, so nothing here ships.
// It has the targets the other modules' tests build for: the desktop JVM and both iPhone targets (the device target
// is there so those modules' iosArm64 test sources resolve; tests run on the simulator). No module has Android host
// tests.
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
