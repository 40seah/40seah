package app.fortyseah.ui

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.RuleKind
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.settings.groupTitle
import app.fortyseah.ui.settings.optionLabel
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.settings.ruleTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RuleTextTest {
    @Test
    fun everyRuleAndOptionHasItsText() {
        SettingsCodec.rules.forEach { card ->
            assertEquals("rule_" + card.key.replace('.', '_').replace('-', '_'), ruleTitle(card.key).key)
            (card.kind as? RuleKind.Choice)?.options?.forEach { option ->
                assertEquals("option_" + option.replace('-', '_'), optionLabel(option).key)
            }
        }
        RuleGroup.entries.forEach { assertEquals("group_" + it.name.lowercase(), groupTitle(it).key) }
        PresetId.entries.forEach { assertEquals("preset_" + it.key.replace('-', '_'), presetTitle(it).key) }
    }

    @Test
    fun everySourceLinksToARuleThatExists() {
        Source.entries.mapNotNull { it.rule }.forEach { key ->
            assertTrue(SettingsCodec.rules.any { it.key == key }, key)
        }
    }
}
