package app.fortyseah.ui

import app.fortyseah.engine.rules.RuleKind
import app.fortyseah.ui.model.RuleCards
import app.fortyseah.ui.settings.optionLabel
import app.fortyseah.ui.settings.ruleTitle
import kotlin.test.Test
import kotlin.test.assertEquals

class RuleTextTest {
    @Test
    fun everyRuleAndOptionHasItsText() {
        RuleCards.all.forEach { card ->
            assertEquals("rule_" + card.key.replace('.', '_').replace('-', '_'), ruleTitle(card.key).key)
            (card.kind as? RuleKind.Choice)?.options?.forEach { option ->
                assertEquals("option_" + option.replace('-', '_'), optionLabel(option).key)
            }
        }
    }
}
