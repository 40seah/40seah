package app.fortyseah.engine.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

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
    fun oneRowNamesEachQuestionAndLineAndOnlySuchARowLeavesOneToHerRav() {
        val rows = Presets.table.topics.flatMap { it.rows }
        val named = rows.mapNotNull { it.leaves }
        assertEquals((RavQuestion.entries + RavLine.entries).toSet(), named.toSet())
        assertEquals(named.distinct(), named)
        rows.filter { row -> row.cells.values.any { PresetTable.LEFT_TO_HER_RAV in it.value } }.forEach { row ->
            assertNotNull(row.leaves, row.label)
        }
    }

    @Test
    fun eachPresetLeavesTheseToHerRav() {
        // Its sefer sends her to a rav or has no ruling (ADR 0147), or the app does not follow it yet (ADR 0154). A child
        // leaves what its root does, but in a cell of its own.
        val generalAshkenazi =
            setOf(
                RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH,
                RavLine.HEFSEK_AFTER_SUNSET,
                RavLine.ONAH_BEGINS_SOONER,
            )
        val shulchanAruch =
            setOf(
                RavQuestion.YOM_TOV_FOR_A_VISITOR,
                RavQuestion.SIGHTING_AFTER_SUNSET,
                RavLine.SEVEN_DAYS_END_SOONER,
                RavLine.ONAH_BEGINS_SOONER,
            )
        assertEquals(
            mapOf(
                PresetId.CHASSIDISH to
                    setOf(
                        RavQuestion.YOM_TOV_FOR_A_VISITOR,
                        RavLine.HEFSEK_AFTER_SUNSET,
                        RavLine.DAY_30_AFTER_A_DAY_ONSET,
                        RavLine.ONAH_BEGINS_SOONER,
                    ),
                PresetId.GENERAL_ASHKENAZI to generalAshkenazi,
                PresetId.MORDECHAI_WILLIG to generalAshkenazi,
                PresetId.CHABAD to setOf(RavQuestion.YOM_TOV_FOR_A_VISITOR, RavLine.ONAH_BEGINS_SOONER),
                PresetId.SHULCHAN_ARUCH to shulchanAruch,
                PresetId.OVADIA_YOSEF to
                    shulchanAruch + RavQuestion.LONG_CYCLES_AFTER_A_PAUSE,
                PresetId.MORDECHAI_ELIYAHU to
                    setOf(
                        RavQuestion.SIGHTING_AFTER_SUNSET,
                        RavQuestion.MISSED_BEDIKAH_DAY,
                    ),
            ),
            PresetId.bases.associateWith { Presets.table.leftToRav(it) },
        )
    }

    @Test
    fun aFixedRowThatNamesNoQuestionOrLineTheAppHasIsRefused() {
        val heading = PRESET_TABLE.single { it.endsWith(" (`next-thirtieth`)") }
        assertFailsWith<IllegalArgumentException> {
            PresetTable.parse(edited(heading) { it.replace("next-thirtieth", "next-thirtieths") })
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
    fun aChildWithNoCellOfItsOwnIsRuledByItsRoot() {
        val without = PresetTable.parse(withoutCell(longCycles, PresetId.OVADIA_YOSEF))
        assertEquals(PresetId.SHULCHAN_ARUCH, without.ruledBy(longCycles, PresetId.OVADIA_YOSEF))
        assertEquals(PresetId.OVADIA_YOSEF, Presets.table.ruledBy(longCycles, PresetId.OVADIA_YOSEF))
        assertEquals(PresetId.SHULCHAN_ARUCH, Presets.table.ruledBy(longCycles, PresetId.SHULCHAN_ARUCH))
    }

    @Test
    fun aCellThatOpensAsTheRootLeavesTheRulingToTheRoot() {
        val missing30th = SettingsCodec.rule("vestos.missing-30th")
        assertEquals(PresetId.SHULCHAN_ARUCH, Presets.table.ruledBy(missing30th, PresetId.OVADIA_YOSEF))
        assertEquals(PresetId.MORDECHAI_ELIYAHU, Presets.table.ruledBy(missing30th, PresetId.MORDECHAI_ELIYAHU))
    }

    @Test
    fun aMootValueIsNobodysRulingAlsoWhereItIsTheRoots() {
        val afterABirth = SettingsCodec.rule("vestos.kavua-within-24-months")
        assertNull(Presets.table.ruledBy(afterABirth, PresetId.MORDECHAI_ELIYAHU))
        assertEquals(PresetId.SHULCHAN_ARUCH, Presets.table.ruledBy(afterABirth, PresetId.SHULCHAN_ARUCH))
        val day31Alone = SettingsCodec.rule("vestos.day-31-alone")
        assertNull(Presets.table.ruledBy(day31Alone, PresetId.OVADIA_YOSEF))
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
