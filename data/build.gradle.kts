plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    jvm()

    android {
        namespace = "app.fortyseah.data"
        // Run the common tests on the Android JVM too.
        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":engine"))
            // Stored rows and change records are JSON, so backup and sync can carry them unchanged.
            implementation(libs.kotlinx.serialization.json)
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
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        getByName("androidHostTest").dependencies {
            // Host tests run on the JVM without Android's SQLite, so they use the JDBC driver.
            implementation(libs.sqldelight.sqlite.driver)
        }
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
