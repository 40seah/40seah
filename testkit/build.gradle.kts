// 40seah's own fixtures, for the tests of its modules (ADRs 0024 and 0159); nothing here ships.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    compilerOptions { optIn.add("app.fortyseah.store.StoreParts") }

    sourceSets {
        commonMain.dependencies {
            api(project(":testing"))
            api(project(":data"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
