import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    // The desktop JVM and Android share javax.crypto, so the export cipher is written once, in javaMain.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("java") {
                withJvm()
                withCompilations { it.target.name == "android" }
            }
        }
    }

    jvm()

    android {
        namespace = "app.fortyseah.data"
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
        commonTest {
            // The fixtures every module's tests share (TestPlaces, TestClock), compiled into each one's tests.
            kotlin.srcDir(rootProject.file("test-fixtures/kotlin"))
            dependencies {
                implementation(libs.kotlin.test)
            }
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
