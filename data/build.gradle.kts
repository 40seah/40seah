import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "app.fortyseah.data"
        withDeviceTest { instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
    }
    // The entries, the replay of records and sharing write rows of their own.
    compilerOptions { optIn.add("app.fortyseah.store.StoreParts") }
    // Its tests open the database, and SQLDelight's plugin links the iPhone's SQLite only in `store`, which has it.
    targets.withType<KotlinNativeTarget>().configureEach { binaries.all { linkerOpts("-lsqlite3") } }

    sourceSets {
        commonMain.dependencies {
            api(project(":engine"))
            api(project(":store"))
            implementation(libs.kotlinx.coroutines.core)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.kotlin.test.junit)
            implementation(libs.androidx.test.runner)
        }
        jvmTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// -Pfortyseah.relay=http://127.0.0.1:8787 is a relay that is running, for RealRelayTest, which is skipped without one;
// -Pfortyseah.histories=20000 is how many SharingHistoriesTest plays.
tasks.named<Test>("jvmTest") {
    for (name in listOf("fortyseah.relay", "fortyseah.histories")) {
        providers.gradleProperty(name).orNull?.let { systemProperty(name, it) }
    }
    if (providers.gradleProperty("fortyseah.relay").isPresent) {
        inputs
            .files(rootDir.resolve("relay/src"), rootDir.resolve("relay/Dockerfile"))
            .withPropertyName("relay")
            .withPathSensitivity(PathSensitivity.RELATIVE)
    }
}
