package app.fortyseah.ui

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.MinhagChange
import app.fortyseah.ui.settings.shortOptionLabel
import app.fortyseah.zmanim.CalendarTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** What a switch of minhag changes, as the app says before it. */
class MinhagChangeTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))

    private fun model() = AppModel(freshStore(clock), NoPlatform, clock)

    /** Every pair of named minhagim, as the settings before and after a switch. */
    private val switches =
        PresetId.bases.flatMap { from -> PresetId.bases.map { MinhagChange(Presets.of(from), Presets.of(it)) } }

    @Test
    fun everyRuleThatDiffersIsCountedOnceAndNoOther() =
        switches.forEach { change ->
            val differ = SettingsCodec.rules.filter { it.value(change.from) != it.value(change.to) }
            assertEquals(differ, change.rules)
            assertEquals(differ.size + change.times.size, change.size)
            assertEquals(change.from.preset == change.to.preset, change.size == 0, "${change.from.preset}")
        }

    @Test
    fun aNightfallOfAnotherMinhagIsCountedButIsNotHersToLose() {
        val change = MinhagChange(Presets.of(PresetId.GENERAL_ASHKENAZI), Presets.of(PresetId.CHABAD))
        assertTrue(CalendarTime.NIGHTFALL in change.times)
        assertEquals(emptyList(), change.lostTimes)
        assertFalse(change.keepsRules)
    }

    @Test
    fun aRuleHerRavAnsweredIsNotCounted() {
        val model = model()
        val question = RavQuestion.SIGHTING_AFTER_SUNSET
        val rule = checkNotNull(SettingsCodec.ruleFor(question))
        val differing =
            PresetId.bases.first { rule.value(Presets.of(it)) != rule.value(model.settings.halachic()) }

        fun counts() = rule in MinhagChange(model.settings.halachic(), model.settings.afterChoosing(differing)).rules
        assertTrue(counts())
        // Not the other minhag's own ruling, which would differ in nothing even without his answer kept.
        model.settings.answerRav(question, rule.options.first { it != rule.value(Presets.of(differing)) })
        assertFalse(counts())
    }

    @Test
    fun whatIsShownIsWhatIsSaved() {
        // From each minhag, from a Custom of her own, and from a minhag she picked after it.
        val starts = PresetId.bases.map { false to it } + listOf(true to PresetId.CUSTOM, true to PresetId.CHABAD)
        for ((hersFirst, start) in starts) {
            PresetId.entries.forEach { pick ->
                val model = model()
                if (hersFirst) model.withCustomOfHerOwn()
                model.settings.choosePreset(start)
                val shown = model.settings.afterChoosing(pick)
                model.settings.choosePreset(pick)
                assertEquals(shown, model.settings.halachic(), "$pick after $start")
            }
        }
    }

    @Test
    fun theTwoValuesOfAChangeNeverReadTheSame() =
        inEveryLanguage { language, _ ->
            val same =
                switches.flatMap { change ->
                    change.rules.filter { rule ->
                        val (new, old) = listOf(change.to, change.from).map { string(shortOptionLabel(rule.value(it))) }
                        new == old
                    }
                }
            assertEquals(emptyList(), same.map { it.key }.distinct(), language)
        }
}
