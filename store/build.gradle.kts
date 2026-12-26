// The phone's own database: its file, change log and settings. Shared with the zmanim app, so no niddah rule (ADR 0107).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    android {
        namespace = "app.fortyseah.store"
    }
    compilerOptions { optIn.add("app.fortyseah.store.StoreParts") }

    sourceSets {
        commonMain.dependencies {
            api(project(":zmanim"))
            // Stored rows and change records are JSON, so backup and sync can carry them unchanged.
            api(libs.kotlinx.serialization.json)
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
    }
}

sqldelight {
    databases {
        create("FortyseahDatabase") {
            packageName.set("app.fortyseah.store.db")
            // One snapshot per released schema version (1.db, 2.db, ...), written by
            // `./gradlew :store:generateCommonMainFortyseahDatabaseSchema` before a release that changes the schema.
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            // `check` fails if the .sqm migrations, applied to the snapshots, do not give the current schema.
            verifyMigrations.set(true)
        }
    }
}
