package app.fortyseah.ui

import app.fortyseah.design.text.named
import app.fortyseah.engine.facts.Caution
import app.fortyseah.engine.facts.OnahReason
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.settings.groupTitle
import app.fortyseah.ui.settings.optionLabel
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.settings.ravQuestionTitle
import app.fortyseah.ui.settings.ruleTitle
import app.fortyseah.ui.settings.shortOptionLabel
import app.fortyseah.ui.settings.shortRuleTitle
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
}
