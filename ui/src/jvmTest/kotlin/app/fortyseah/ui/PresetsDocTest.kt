package app.fortyseah.ui

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * docs/presets/<preset>.md gives every Custom rule a row with its sources, names no key the app lacks, and names in
 * code the option the preset has; a child's row says **override** exactly where it differs from its root.
 */
class PresetsDocTest {
    /** An option as the code names it, in backticks: `DAY_30`. */
    private val optionCode = Regex("`([A-Z0-9_]+)`")

    /** A row: | rule | `key` | value | who holds it | who holds otherwise |. */
    private fun rows(preset: PresetId): List<List<String>> =
        File(SourceScan.root, "docs/presets/${preset.key}.md")
            .readLines()
            .map { line -> line.split('|').map(String::trim) }
            .filter { cells -> cells.size > 2 && cells[2].matches(Regex("`[\\w.-]+`")) }

    @Test
    fun everyRuleHasItsRowWithItsSources() {
        PresetId.bases.forEach { preset ->
            val rows = rows(preset)
            val keys = rows.map { it[2].trim('`') }
            assertEquals(keys.size, keys.toSet().size, "${preset.key}: a key in two rows")
            assertEquals(SettingsCodec.rules.map { it.key }.sorted(), keys.sorted(), preset.key)
            rows.forEach { assertTrue(it[3].isNotEmpty() && it[4].isNotEmpty(), "${preset.key} ${it[2]}: its sources") }
        }
    }

    @Test
    fun everyValueNamesThePresetsOptionAndEveryOverrideIsMarked() {
        PresetId.bases.forEach { preset ->
            val settings = Presets.of(preset)
            val root = preset.root?.let(Presets::of)
            rows(preset).forEach { row ->
                val rule = SettingsCodec.rule(row[2].trim('`'))
                val named = optionCode.findAll(row[3]).map { it.groupValues[1].lowercase().replace('_', '-') }
                val where = "${preset.key} ${rule.key}"
                assertEquals(listOf(rule.value(settings)), named.filter { it in rule.options }.toList(), where)
                val differs = root != null && rule.value(root) != rule.value(settings)
                assertEquals(differs, "**override**" in row[3], "$where: **override** where it differs from its root")
            }
        }
    }
}
