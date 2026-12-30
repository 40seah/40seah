// The zmanim app, "Zmanim & Jewish Calendar", for Android (ADR 0132). What every Android app of the project needs is in
// the root build file.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.licensee)
}

android {
    namespace = "app.fortyseah.zmanim.android"

    defaultConfig {
        applicationId = "app.fortyseah.zmanim"
        versionCode = 1
        versionName = "0.1.1"
    }
}

// Android looks for Hebrew and Yiddish under their old codes alone. The root build file copies the modules' texts so.
abstract class AliasLanguages : Sync() {
    @get:OutputDirectory
    abstract val folder: DirectoryProperty
}

val aliasAndroidLanguages =
    tasks.register<AliasLanguages>("aliasAndroidLanguages") {
        for ((language, old) in listOf("he" to "iw", "yi" to "ji")) {
            from("src/main/res/values-$language") { into("values-$old") }
            from("src/main/res/drawable-$language-nodpi") { into("drawable-$old-nodpi") }
        }
        into(folder)
    }

androidComponents {
    onVariants { it.sources.res?.addGeneratedSourceDirectory(aliasAndroidLanguages, AliasLanguages::folder) }
}

dependencies {
    implementation(project(":luach-ui"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.remoteviews)
    // Installs the baseline profile (gradle/baseline) on phones whose store does not, such as F-Droid.
    implementation(libs.androidx.profileinstaller)
}
