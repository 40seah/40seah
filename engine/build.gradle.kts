plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    android {
        namespace = "app.fortyseah.engine"
    }

    sourceSets {
        commonMain.dependencies {
            // Places, dates and zmanim are part of the engine's public API.
            api(project(":zmanim"))
        }
        commonTest.dependencies {
            implementation(project(":testkit"))
        }
        jvmTest.dependencies {
            // Parses the golden fixtures in jvmTest/resources/fixtures; never shipped.
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

// docs/presets/presets.md, every preset's rulings, built in as its lines; Presets reads it through PresetTable. Not a
// Compose resource, as the changelogs are: the engine has no Compose, and reads its presets at once, not suspended.
val writePresetTable =
    tasks.register("writePresetTable") {
        val table = rootProject.layout.projectDirectory.file("docs/presets/presets.md")
        val code = layout.buildDirectory.dir("generated/presetTable")
        inputs.file(table)
        outputs.dir(code)
        doLast {
            val lines =
                table.asFile.readLines().joinToString("") { line ->
                    val escaped = line.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$")
                    "        \"$escaped\",\n"
                }
            val header = "package app.fortyseah.engine.rules\n\ninternal val PRESET_TABLE: List<String> =\n"
            code.get().file("PresetTableText.kt").asFile.writeText("$header    listOf(\n$lines    )\n")
        }
    }
kotlin.sourceSets.commonMain { kotlin.srcDir(writePresetTable) }
