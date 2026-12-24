plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    android {
        namespace = "app.fortyseah.data"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":engine"))
            // Stored rows and change records are JSON, so backup and sync can carry them unchanged.
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.sqldelight.android.driver)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)
        }
        jvmMain.dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
        jvmTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// A relay that is running, for RealRelayTest, which is skipped without one: -Pfortyseah.relay=http://127.0.0.1:8787.
tasks.named<Test>("jvmTest") {
    providers.gradleProperty("fortyseah.relay").orNull?.let {
        systemProperty("fortyseah.relay", it)
        inputs
            .files(rootDir.resolve("relay/src"), rootDir.resolve("relay/Dockerfile"))
            .withPropertyName("relay")
            .withPathSensitivity(PathSensitivity.RELATIVE)
    }
}

sqldelight {
    databases {
        create("FortyseahDatabase") {
            packageName.set("app.fortyseah.data.db")
            // One snapshot per released schema version (1.db, 2.db, ...), written by
            // `./gradlew :data:generateCommonMainFortyseahDatabaseSchema` before a release that changes the schema.
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            // `check` fails if the .sqm migrations, applied to the snapshots, do not give the current schema.
            verifyMigrations.set(true)
        }
    }
}
