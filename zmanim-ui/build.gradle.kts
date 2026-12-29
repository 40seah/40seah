// The zmanim page, the location page and the city list: shared by 40seah and the zmanim app (ADR 0039).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "app.fortyseah.zmanim.ui"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":design"))
            // Where she is, kept on the phone.
            api(project(":store"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.zmanim.ui.res"
    // 40seah names Shabbos and another city from this text too.
    publicResClass = true
}
