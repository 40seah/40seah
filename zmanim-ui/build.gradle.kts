// The zmanim page, place search and the city list: shared by 40seah and the zmanim app (ADR 0039).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvm()

    android {
        namespace = "app.fortyseah.zmanim.ui"
        // Packs the on-screen text and the city list (composeResources) into the Android app.
        androidResources {
            enable = true
        }
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":design"))
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.zmanim.ui.res"
    // 40seah names Shabbos and another city from this text too.
    publicResClass = true
}
