// Desktop build: a fast way to run the shared screens on a Linux machine. Not a release target.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

dependencies {
    implementation(project(":ui"))
    implementation(libs.compose.ui)
}

compose.desktop {
    application {
        mainClass = "app.fortyseah.desktop.MainKt"
    }
}
