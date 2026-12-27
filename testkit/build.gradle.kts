// The fixtures every module's tests share (ADR 0024); nothing here ships.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    compilerOptions { optIn.add("app.fortyseah.store.StoreParts") }

    sourceSets {
        commonMain.dependencies {
            api(project(":data"))
            implementation(libs.kotlinx.coroutines.core)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)
        }
        jvmMain.dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}
