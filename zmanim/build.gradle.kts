// Zmanim, Hebrew dates and the city list: shared by 40seah and the zmanim app, so no niddah rule goes here (ADR 0039).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    android {
        namespace = "app.fortyseah.zmanim"
    }

    sourceSets {
        commonMain.dependencies {
            // Dates and instants are part of the module's public API.
            api(libs.kotlinx.datetime)
            api(libs.kosherkotlin)
            implementation(libs.hebrewnumerals)
        }
        jvmTest.dependencies {
            // Reference implementation for the KosherKotlin comparison suite; never shipped.
            implementation(libs.kosherjava)
        }
    }
}

// The KosherJava comparison runs in full when FORTYSEAH_ORACLE=full (CI nightly and on zmanim changes), and as a
// sample otherwise. The value is a test input, so the build cache keeps the two results apart.
tasks.withType<Test>().configureEach {
    systemProperty("fortyseah.oracle", providers.environmentVariable("FORTYSEAH_ORACLE").getOrElse("sample"))
}
