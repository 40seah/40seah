import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// Desktop build: a fast way to run the shared screens on a Linux machine. Not a release target.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.licensee)
}

dependencies {
    implementation(project(":ui"))
    // Compose desktop artifacts carry binaries for every desktop OS; packaging drops the others.
    implementation(libs.compose.ui)
}

compose.desktop {
    application {
        mainClass = "app.fortyseah.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Dmg)
            packageName = "fortyseah"
            packageVersion = "0.1.0"
        }
    }
}

licensee {
    allow("Apache-2.0")
    allow("MIT")
    allow("BSD-2-Clause")
    allow("BSD-3-Clause")
    // Zmanim library. LGPL-2.1 is compatible with this app's GPL-3.0; its POM names the license in a form
    // licensee does not map to an SPDX ID, so it is allowed by name (ADR 0004).
    allowDependency("io.github.kdroidfilter", "kosherkotlin-jvm", libs.versions.kosherkotlin.get()) {
        because("LGPL-2.1, compatible with GPL-3.0")
    }
}
