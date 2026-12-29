package app.fortyseah.ui

import app.fortyseah.design.text.named
import app.fortyseah.design.text.namedOrNull
import app.fortyseah.engine.facts.Caution
import app.fortyseah.engine.facts.OnahReason
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.settings.groupTitle
import app.fortyseah.ui.settings.optionLabel
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.settings.ravQuestionTitle
import app.fortyseah.ui.settings.ruleTitle
import app.fortyseah.ui.settings.shortOptionLabel
import app.fortyseah.ui.settings.shortRuleTitle
import app.fortyseah.ui.settings.textNamed
import app.fortyseah.ui.text.text
import app.fortyseah.zmanim.CalendarTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class RuleTextTest {
    @Test
    fun everyRuleAndOptionHasItsText() {
        SettingsCodec.rules.forEach { card ->
            val rule = "rule_" + card.key.replace('.', '_').replace('-', '_')
            // Dawn's is the time's own name.
            assertEquals(if (rule == "rule_time_dawn") "zman_dawn" else rule, ruleTitle(card.key).key)
            card.options.forEach { option ->
                assertEquals("option_" + option.replace('-', '_'), optionLabel(option).key)
            }
        }
        RuleGroup.entries.forEach { assertEquals("group_" + it.name.lowercase(), groupTitle(it).key) }
        PresetId.entries.forEach { assertEquals("preset_" + it.key.replace('-', '_'), presetTitle(it).key) }
        // Each question for her rav has a title, its rule's or its own, for its page and dialog.
        RavQuestion.entries.forEach { assertNotNull(ravQuestionTitle(it)) }
        // Each of the calendar's times says, on its card, what the calendar counts from it.
        CalendarTime.entries.forEach { Res.allStringResources.named(it.key + ".note") }
    }

    @Test
    fun aShortNameOrValueIsUsedWhereThereIsOneAndTheFullTextElsewhere() {
        assertEquals("rule_vestos_during_the_onah_short", shortRuleTitle("vestos.during-the-onah").key)
        assertEquals("option_affection_a_stringency_short", shortOptionLabel("affection-a-stringency").key)
        assertEquals(ruleTitle("time.dawn"), shortRuleTitle("time.dawn"))
        assertEquals(optionLabel("kept"), shortOptionLabel("kept"))
    }

    @Test
    fun everyCautionAndOnahReasonHasItsText() {
        // Each is found by name, so a new entry with no text fails here rather than on Today.
        Caution.entries.forEach { assertNotNull(it.text) }
        OnahReason.entries.forEach { assertNotNull(it.text) }
    }

    @Test
    fun everySourceLinksToARuleThatExists() {
        Source.entries.forEach { source ->
            // Each throws when its rule or string is missing. From Chassidish, its own value has the text, as does
            // each option with text of its own; any other has none, as the plain text would not be its ruling.
            assertNotNull(source.title)
            val rule = SettingsCodec.rule(source.rule)
            val chassidish = rule.value(Presets.of(PresetId.CHASSIDISH))
            rule.options.forEach {
                val own = Res.allStringResources.namedOrNull("${source.title.key}_${it}_ruling") != null
                val expected = if (own || it == chassidish) 2 else 0
                val notes = source.notes(source.withOption(PresetId.UNSTORED, it))
                assertEquals(expected, notes.size, "${source.rule} $it")
            }
        }
    }

    @Test
    fun eachOptionOfWhatAnOnahForbidsHasItsOwnTextUnderEveryPreset() {
        val source = Source.DURING_THE_ONAH
        PresetId.bases.forEach { base ->
            SettingsCodec.rule(source.rule).options.forEach { option ->
                val own = listOf("ruling", "citation").map { textNamed("${source.title.key}_${option}_$it") }
                assertEquals(own, source.notes(source.withOption(base, option)), "${base.key} $option")
            }
        }
    }

    @Test
    fun chabadHasOnlyWhatAnOnahForbidsAndItsOwnMikvahNightOnAnOnahUnderSources() {
        val chabad = Presets.of(PresetId.CHABAD)
        assertEquals(
            setOf(Source.DURING_THE_ONAH, Source.MIKVAH_NIGHT_ONAH),
            Source.entries
                .filter {
                    it.shown(chabad)
                }.toSet(),
        )
    }

    /** Custom from [base] with this source's rule set to [option]. */
    private fun Source.withOption(
        base: PresetId,
        option: String,
    ) = assertNotNull(SettingsCodec.change(Presets.custom(base), rule, option))
}
