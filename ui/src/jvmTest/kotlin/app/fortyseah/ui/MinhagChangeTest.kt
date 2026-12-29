package app.fortyseah.ui

import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.VestOnahOnMikvahNight
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.customSeparation
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.MinhagChange
import app.fortyseah.ui.model.isMoot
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

    /** [MinhagChange.from] with all that the change lists, and what does nothing in either minhag, as in the other. */
    private fun MinhagChange.done(): HalachicSettings {
        val moot = SettingsCodec.rules.filter { from.isMoot(it) && to.isMoot(it) }
        val rules = (rules + moot).fold(from) { settings, rule -> rule.with(settings, rule.value(to)) }
        val times = times.fold(rules.time) { time, one -> one.read(time, one.stored(to.time)) }
        return rules.copy(
            preset = to.preset,
            base = to.base,
            time = if (changesHavdalah) times.copy(havdalah = to.time.havdalah) else times,
        )
    }

    @Test
    fun whatIsListedIsAllThatDiffersAndNothingElse() =
        switches.forEach { change ->
            val names = "${change.from.preset} to ${change.to.preset}"
            // The whole of the settings, so a time or a rule that no list has is missed here.
            assertEquals(change.to, change.done(), names)
            assertEquals(change.from.preset == change.to.preset, change.size == 0, names)
        }

    @Test
    fun aSwitchToChabadOrFromItTellsWhenShabbosEnds() {
        val chabad = Presets.of(PresetId.CHABAD)
        val others = (PresetId.bases - PresetId.CHABAD).map(Presets::of)
        others.forEach {
            assertTrue(MinhagChange(it, chabad).changesHavdalah)
            assertTrue(MinhagChange(chabad, it).changesHavdalah)
        }
        assertFalse(MinhagChange(others.first(), others.last()).changesHavdalah)
        val model = model()
        val drawn = model.textsOn(Card.MinhagChanges(PresetId.CHABAD))
        assertTrue("Now: 72 minutes\nWill be: 8.5°" in drawn, "$drawn")
        assertTrue(drawn.any { it.endsWith("Will be: Decided by another rule") }, "she keeps no Or Zarua onah there")
    }

    @Test
    fun aRuleThatDoesNothingInEitherMinhagIsNotCounted() {
        val rule = SettingsCodec.rule("separation.moved-onto-yom-tov")
        val (general, sephardi) = listOf(PresetId.GENERAL_ASHKENAZI, PresetId.SHULCHAN_ARUCH).map(Presets::of)
        assertTrue(rule in SettingsCodec.unlike(general, sephardi))
        assertFalse(rule in MinhagChange(general, sephardi).rules)
        // In a Custom of her own it may count again, by a rule she changed.
        val hers =
            customSeparation(
                PresetId.GENERAL_ASHKENAZI,
            ) { it.copy(vestOnahOnMikvahNight = VestOnahOnMikvahNight.MOVES) }
        assertTrue(rule in MinhagChange(hers, sephardi).rules)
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
    fun anAnswerOfHerRavIsNotARuleOfHerOwn() {
        val model = model()
        model.settings.answerRav(RavQuestion.MISSED_BEDIKAH_DAY, RAV_EACH_TIME)
        model.settings.choosePreset(PresetId.MORDECHAI_ELIYAHU)
        model.settings.choosePreset(PresetId.CUSTOM)
        assertFalse(model.settings.keepsCustomRules())
        assertFalse(MinhagChange(model.settings.halachic(), Presets.of(PresetId.CHABAD)).keepsRules)
        model.settings.choosePreset(PresetId.GENERAL_ASHKENAZI)
        model.settings.choosePreset(PresetId.CUSTOM)
        assertEquals(PresetId.GENERAL_ASHKENAZI, model.settings.halachic().base)
    }

    @Test
    fun whatIsShownIsWhatIsSaved() {
        // From each minhag, from a Custom of her own, and from a minhag she picked after it.
        val starts = PresetId.bases.map { false to it } + listOf(true to PresetId.CUSTOM, true to PresetId.CHABAD)
        for ((hersFirst, start) in starts) {
            PresetId.entries.forEach { pick ->
                val model = model()
                model.settings.answerRav(RavQuestion.MISSED_BEDIKAH_DAY, RAV_EACH_TIME)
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
