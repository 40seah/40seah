package app.fortyseah.engine.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** docs/presets/presets.md, built in as [PRESET_TABLE]: every preset's values, and what the table may not hold. */
class PresetTableTest {
    private val longCycles = SettingsCodec.rule("vestos.long-cycles")

    /** The table with [line] changed by [change], which must change it. */
    private fun edited(
        line: String,
        change: (String) -> String,
    ): List<String> {
        val at = PRESET_TABLE.indexOf(line).also { check(it >= 0) { line } }
        return PRESET_TABLE.toMutableList().apply { set(at, change(line)) }
    }

    /** The table without [preset]'s cell (its value and two lines of sources) in the row of [rule]. */
    private fun withoutCell(
        rule: Rule,
        preset: PresetId,
    ): List<String> {
        val row = PRESET_TABLE.indexOfFirst { it.startsWith("### `${rule.key}`") }
        val cell = (row until PRESET_TABLE.size).first { PRESET_TABLE[it].startsWith("- `${preset.key}`: ") }
        return PRESET_TABLE.filterIndexed { i, _ -> i !in cell..cell + 2 }
    }

    @Test
    fun aCellLeavesARuleToHerRavOnlyWhereTheRuleNamesItsQuestion() {
        // A cell's "left to her rav" raises its question (ADR 0087): its rule must name one, and a rule that names one
        // must be left to her rav by some preset, unless every root finds it moot.
        val rows = Presets.table.topics.flatMap { it.rows }
        rows.filter { row -> row.cells.values.any { PresetTable.LEFT_TO_HER_RAV in it.value } }.forEach { row ->
            assertNotNull(row.rule?.question, row.label)
        }
        rows.mapNotNull { it.rule }.filter { it.question != null }.forEach { rule ->
            val row = rows.single { it.rule == rule }
            val moot =
                PresetId.bases.all {
                    "moot" in
                        Presets.table
                            .cell(row, it)
                            ?.value
                            .orEmpty()
                }
            assertTrue(moot || PresetId.bases.any { rule.question in Presets.table.leftToRav(it) }, rule.key)
        }
    }

    @Test
    fun everyPresetHasAValueForEveryRule() {
        PresetId.bases.forEach { preset ->
            assertEquals(SettingsCodec.rules.toSet(), Presets.table.values(preset).keys, preset.key)
        }
    }

    @Test
    fun aChildWithoutACellTakesItsRootsValue() {
        val ovadiaYosef = PresetTable.parse(withoutCell(longCycles, PresetId.OVADIA_YOSEF))
        assertEquals("always-kept", ovadiaYosef.values(PresetId.OVADIA_YOSEF).getValue(longCycles))
        assertEquals("after-three-past-30", Presets.table.values(PresetId.OVADIA_YOSEF).getValue(longCycles))
    }

    @Test
    fun aRootWithoutACellForARuleIsRefused() {
        assertFailsWith<IllegalArgumentException> { PresetTable.parse(withoutCell(longCycles, PresetId.CHASSIDISH)) }
    }

    @Test
    fun aRuleTheAppLacksIsRefused() {
        val table =
            edited("### `vestos.long-cycles`: Long or short cycles") { it.replace("long-cycles", "longer-cycles") }
        assertFailsWith<IllegalArgumentException> { PresetTable.parse(table) }
    }

    @Test
    fun aValueTheRuleLacksIsRefused() {
        val line = PRESET_TABLE.first { it.startsWith("- `chassidish`: Always kept") }
        assertFailsWith<IllegalArgumentException> {
            PresetTable.parse(edited(line) { it.replace("`ALWAYS_KEPT`", "`NEVER_KEPT`") })
        }
        assertFailsWith<IllegalArgumentException> {
            PresetTable.parse(edited(line) { it.replace("`ALWAYS_KEPT`", "always kept") })
        }
    }

    @Test
    fun aCellWithoutItsSourcesIsRefused() {
        val line = PRESET_TABLE.first { it.startsWith("  - Who holds it: ") }
        assertFailsWith<IllegalArgumentException> { PresetTable.parse(edited(line) { "  - Who holds it:" }) }
    }

    @Test
    fun aPresetWithTwoCellsInARowIsRefused() {
        val line = PRESET_TABLE.first { it.startsWith("- `ovadia-yosef`: ") }
        assertFailsWith<IllegalArgumentException> {
            PresetTable.parse(edited(line) { it.replace("ovadia-yosef", "shulchan-aruch") })
        }
    }

    @Test
    fun aLineThatIsNoPartOfTheTableIsRefused() {
        val line = PRESET_TABLE.first { it.startsWith("  - Who holds otherwise: ") }
        assertFailsWith<IllegalArgumentException> {
            PresetTable.parse(edited(line) { "$it\nA stray line" }.flatMap(String::lines))
        }
    }

    @Test
    fun aPresetTheAppLacksIsRefused() {
        val table = edited("## Preset `chassidish`: Chassidish") { it.replace("chassidish", "belz") }
        assertFailsWith<IllegalArgumentException> { PresetTable.parse(table) }
    }
}
