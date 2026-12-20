package app.fortyseah.ui

import app.fortyseah.engine.facts.Caution
import app.fortyseah.engine.facts.OnahReason
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.CalendarTime
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.settings.groupTitle
import app.fortyseah.ui.settings.optionLabel
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.settings.ruleTitle
import app.fortyseah.ui.text.named
import app.fortyseah.ui.text.text
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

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
            val custom = Presets.custom()
            SettingsCodec.rule(source.rule).options.forEach {
                val settings = assertNotNull(SettingsCodec.change(custom, source.rule, it))
                assertEquals(2, source.notes(settings).size)
            }
        }
        // The help an onah's day card opens has its text under every preset.
        PresetId.bases.forEach { assertTrue(Source.DURING_THE_ONAH.shown(Presets.of(it)), it.key) }
    }
}
