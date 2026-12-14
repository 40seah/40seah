package app.fortyseah.ui

import app.fortyseah.engine.rules.SettingsCodec
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** docs/presets/chassidish.md gives every Custom rule a row with its sources, and names no key the app lacks. */
class PresetsDocTest {
    @Test
    fun everyRuleHasItsRowWithItsSources() {
        // A row: | rule | `key` | Chassidish | who holds it | who holds otherwise |
        val rows =
            File(SourceScan.root, "docs/presets/chassidish.md")
                .readLines()
                .map { line -> line.split('|').map(String::trim) }
                .filter { cells -> cells.size > 2 && cells[2].matches(Regex("`[\\w.-]+`")) }
        val keys = rows.map { it[2].trim('`') }
        assertEquals(keys.size, keys.toSet().size, "a key in two rows")
        assertEquals(SettingsCodec.rules.map { it.key }.sorted(), keys.sorted())
        rows.forEach { assertTrue(it[3].isNotEmpty() && it[4].isNotEmpty(), "${it[2]}: its value and who holds it") }
    }
}
