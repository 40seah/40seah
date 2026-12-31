package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.layoutsOf
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.string
import app.fortyseah.ui.model.setByRav
import app.fortyseah.ui.settings.RuleRow
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.optionLabel
import app.fortyseah.ui.settings.ruleTitle
import app.fortyseah.ui.settings.shortOptionLabel
import app.fortyseah.ui.settings.shortRuleTitle
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Custom's list in short names and values, and each rule explained in full on its own page. */
class CustomListScreenshotTest : ScreenshotTests() {
    private val model =
        sampleModel(Instant.parse("2026-12-11T17:00:00Z")).also { it.settings.choosePreset(PresetId.CUSTOM) }

    /** Rules whose options each take a sentence to tell apart, the longest page first, for the sweep of windows. */
    private val explained =
        listOf(
            "vestos.kavua-with-no-period",
            "vestos.onah-after-travel",
            "vestos.kavua-after-changes",
            "vestos.kavua-missed-in-pregnancy",
            "vestos.kavua-uprooting",
            "vestos.vest-kavua",
            "vestos.outside-her-cycles",
            "vestos.long-cycles",
            "vestos.beinonis-bedikah-days",
            "vestos.reminder-bedikah-until",
            "separation.missed-bedikah-day",
            "separation.bedikah-after-sunset",
        )

    @Composable
    private fun Shown(card: Card) = SettingCard(card, model, NoPlatform)

    /** Custom from a base that lists [rule], so its row is drawn with its arrow, or from the first if none does. */
    private fun listing(rule: Rule): HalachicSettings =
        PresetId.bases.map(Presets::custom).let { all -> all.firstOrNull { !rule.setByRav(it) } ?: all.first() }

    /** Whether the list's row for [rule], in [settings], has its name and value on one line. */
    private fun onOneLine(
        rule: Rule,
        settings: HalachicSettings,
        rtl: Boolean,
    ): Boolean {
        val texts =
            nodesDrawn(rtl, asPage = true, content = {
                Column(Modifier.scrollingPage()) { Section(null) { RuleRow(settings, rule) {} } }
            }) { node -> layoutsOf(node).map { it.lineCount to node.boundsInRoot.center.y } }
        assertEquals(2, texts.size, "${rule.key} draws a name and a value")
        val (name, value) = texts
        return name.first == 1 && value.first == 1 && abs(name.second - value.second) <= 1
    }

    @Test
    fun everyRuleAndOptionFitsOnOneLineInTheList() {
        val wrapped = mutableListOf<String>()
        inEveryLanguage { language, rtl ->
            SettingsCodec.rules.forEach { rule ->
                rule.options
                    .filterNot { onOneLine(rule, rule.with(listing(rule), it), rtl) }
                    .mapTo(wrapped) { "$language ${rule.key} $it" }
            }
        }
        assertEquals(emptyList(), wrapped, "rows of the Custom list that wrap")
    }

    @Test
    fun theCustomListShowsTheShortNamesAndValues() =
        inEveryLanguage { language, _ ->
            val settings = model.settings.halachic()
            val texts = model.textsOn(CardKind.CUSTOM)
            SettingsCodec.rules.filterNot { it.setByRav(settings) }.forEach { rule ->
                val short = string(shortRuleTitle(rule.key))
                val full = string(ruleTitle(rule.key))
                val value = string(shortOptionLabel(rule.value(settings)))
                assertTrue(short in texts, "the short name of ${rule.key} in $language")
                assertTrue(value in texts, "the short value of ${rule.key} in $language")
                assertTrue(full == short || full !in texts, "no full name of ${rule.key} in $language")
            }
        }

    @Test
    fun theCustomListIsWholeOrAScrollAwayInEveryWindow() =
        wholeInEveryWindow(
            "custom",
            mapOf(
                "list" to { Shown(CardKind.CUSTOM) },
                "rule" to { Shown(Card.Rule(DURING_THE_ONAH)) },
                "explained" to { Shown(Card.Rule(explained.first())) },
            ),
        )

    @Test
    fun aRulesPageInLightAndDark() =
        inEveryLanguage { language, rtl ->
            for (key in explained) {
                lightAndDark("custom-page-${key.substringAfter('.')}-$language", rtl) { Shown(Card.Rule(key)) }
            }
        }

    @Test
    fun aRulesPageExplainsItsShortName() =
        inEveryLanguage { _, _ ->
            val expected =
                listOf(shortRuleTitle(DURING_THE_ONAH), ruleTitle(DURING_THE_ONAH)) +
                    SettingsCodec.rule(DURING_THE_ONAH).options.map(::optionLabel)
            model.assertShown(expected.map(::string), Card.Rule(DURING_THE_ONAH))
        }

    /** Dawn has no short name in any language; the other's repeats the full one in Hebrew. */
    @Test
    fun aRulesPageGivesItsFullNameOnce() =
        inEveryLanguage { language, _ ->
            listOf("time.dawn", "vestos.in-pregnancy").forEach { key ->
                val name = string(ruleTitle(key))
                assertEquals(1, model.textsOn(Card.Rule(key)).count { it == name }, "times $key is named in $language")
            }
        }

    private companion object {
        const val DURING_THE_ONAH = "vestos.during-the-onah"
    }
}
