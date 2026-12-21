package app.fortyseah.ui

import app.fortyseah.engine.facts.Caution
import app.fortyseah.engine.facts.OnahReason
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.CalendarTime
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.settings.groupTitle
import app.fortyseah.ui.settings.optionLabel
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.settings.ravQuestionTitle
import app.fortyseah.ui.settings.ruleTitle
import app.fortyseah.ui.settings.textNamed
import app.fortyseah.ui.text.named
import app.fortyseah.ui.text.text
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class RuleTextTest {
    @Test
    fun everyRuleAndOptionHasItsText() {
        SettingsCodec.rules.forEach { card ->
            assertEquals("rule_" + card.key.replace('.', '_').replace('-', '_'), ruleTitle(card.key).key)
            card.options.forEach { option ->
                assertEquals("option_" + option.replace('-', '_'), optionLabel(option).key)
            }
        }
        RuleGroup.entries.forEach { assertEquals("group_" + it.name.lowercase(), groupTitle(it).key) }
        PresetId.entries.forEach { assertEquals("preset_" + it.key.replace('-', '_'), presetTitle(it).key) }
        // Each question for the rav has a title, its rule's or its own, for its page and dialog.
        RavQuestion.entries.forEach { assertNotNull(ravQuestionTitle(it)) }
        // Each of the calendar's times says, on its card, what the calendar counts from it.
        CalendarTime.entries.forEach { Res.allStringResources.named(it.key + ".note") }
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
            // Each throws when its rule or string is missing. From Chassidish, every option has its text.
            assertNotNull(source.title)
            SettingsCodec.rule(source.rule).options.forEach {
                assertEquals(2, source.notes(source.withOption(PresetId.DEFAULT, it)).size)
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
    fun chabadHasOnlyWhatAnOnahForbidsUnderSources() {
        assertEquals(listOf(Source.DURING_THE_ONAH), Source.entries.filter { it.shown(Presets.of(PresetId.CHABAD)) })
    }

    /** Custom from [base] with this source's rule set to [option]. */
    private fun Source.withOption(
        base: PresetId,
        option: String,
    ) = assertNotNull(SettingsCodec.change(Presets.custom(base), rule, option))
}
