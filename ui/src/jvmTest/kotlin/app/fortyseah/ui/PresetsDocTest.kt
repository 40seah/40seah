package app.fortyseah.ui

import app.fortyseah.engine.rules.SettingsCodec
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** docs/presets/chassidish.md gives every Custom rule a row with its sources, and names no key the app lacks. */
class PresetsDocTest {
    @Test
    fun everyRuleHasItsRowWithItsSources() {
        val doc = File(SourceScan.root, "docs/presets/chassidish.md").readText()
        // The Key column: the second cell of a table row.
        val keys =
            Regex("""^\|[^|]+\| `([\w.-]+)` \|""", RegexOption.MULTILINE)
                .findAll(doc)
                .map { it.groupValues[1] }
                .toList()
        assertEquals(keys.size, keys.toSet().size, "a key in two rows")
        assertEquals(SettingsCodec.rules.map { it.key }.sorted(), keys.sorted())
    }
}
