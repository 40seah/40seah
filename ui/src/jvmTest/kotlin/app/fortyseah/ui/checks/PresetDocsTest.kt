package app.fortyseah.ui.checks

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import kotlin.test.Test
import kotlin.test.assertEquals

/** The preset docs are views of docs/presets/presets.md, written by `docker/dev.sh gradle :ui:presetDocs`. */
class PresetDocsTest {
    @Test
    fun everyPresetDocIsWrittenFromTheTable() {
        PresetId.bases.forEach { preset ->
            val path = PresetDocs.path(preset)
            val expected = PresetDocs.render(Presets.table, preset)
            assertEquals(expected, SourceScan.file(path).readText(), "$path: run docker/dev.sh gradle :ui:presetDocs")
        }
    }

    @Test
    fun theFolderHoldsOnlyTheTableItsRulesAndOneDocPerPreset() {
        val docs =
            SourceScan
                .file("docs/presets")
                .list()
                .orEmpty()
                .sorted()
        val expected = PresetId.bases.map { PresetDocs.path(it).substringAfterLast('/') } + "presets.md" + "AGENTS.md"
        assertEquals(expected.sorted(), docs)
    }
}
