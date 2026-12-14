// Builds the city list that ships in the app from GeoNames files, on a developer machine or in the city list
// workflow; the tool itself is never shipped. Usage: see tools/placelist/README.md.
plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    // The file format and search keys come from the shared module, so the app reads exactly what this writes.
    implementation(project(":zmanim"))
    testImplementation(libs.kotlin.test)
}

application {
    mainClass.set("app.fortyseah.tools.placelist.MainKt")
}

tasks.named<JavaExec>("run") {
    // Paths given on the command line are relative to the directory Gradle was started from.
    workingDir = rootDir
    maxHeapSize = "2g"
}
