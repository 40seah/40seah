// The design system and the date and time text: shared by 40seah and the zmanim app (ADR 0039).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "app.fortyseah.design"
    }

    sourceSets {
        commonMain.dependencies {
            // Hebrew dates, for the date text and the date picker.
            api(project(":zmanim"))
            // Every screen is built on these through the shared pieces, so they come with the module.
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui)
            api(libs.compose.material3)
            // Material's frame for an app's tabs: the bar or rail a window calls for.
            implementation(libs.compose.material3.navigation.suite)
            api(libs.compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            // The permission prompt, whose answer comes back to the activity.
            api(libs.androidx.activity.compose)
        }
        named("javaMain") {
            dependencies { implementation(libs.zxing.core) }
        }
    }
}

compose.resources {
    packageOfResClass = "app.fortyseah.design.res"
    // The modules built on this one show its text too, such as Cancel and the weekdays.
    publicResClass = true
}
