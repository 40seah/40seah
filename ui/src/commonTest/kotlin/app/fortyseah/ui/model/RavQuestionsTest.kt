package app.fortyseah.ui.model

import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.leavesToRav
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RavQuestionsTest {
    private val chassidish = Presets.of(PresetId.CHASSIDISH)
    private val day29 = RavQuestion.ONAH_BEFORE_BEINONIS
    private val rule = SettingsCodec.ruleFor(day29)!!

    @Test
    fun aQuestionIsOpenOnlyWhereThePresetLeavesItToTheRav() {
        // Chassidish keeps day 29's day onah awaiting the rav; Shulchan Aruch rules it not kept (SA 184:2).
        assertTrue(chassidish.leavesToRav(day29))
        assertFalse(Presets.of(PresetId.SHULCHAN_ARUCH).leavesToRav(day29))
        assertTrue(rule.setByRav(chassidish))
        assertFalse(rule.setByRav(Presets.of(PresetId.SHULCHAN_ARUCH)))
        // A notice with no rule is always open.
        assertTrue(Presets.of(PresetId.SHULCHAN_ARUCH).leavesToRav(RavQuestion.MONTHS_AFTER_A_BIRTH))
    }

    @Test
    fun thePageListsWhatIsRaisedThenTheOtherOpenOnesThenHisAnswers() {
        val answered = SettingsCodec.withRavAnswers(chassidish, mapOf(RavQuestion.EARLY_DAWN to RAV_EACH_TIME))
        val page = ravPage(listOf(day29), answered)
        assertEquals(listOf(day29), page.raised)
        assertTrue(day29 !in page.others && RavQuestion.EARLY_DAWN !in page.others)
        assertTrue(RavQuestion.UPROOTING_WITHOUT_BEDIKAH in page.others)
        assertEquals(mapOf(RavQuestion.EARLY_DAWN to RAV_EACH_TIME), page.answered)
    }

    @Test
    fun onlyAnAnswerThatChangesTheRuleIsMarkedChanged() {
        fun answered(answer: String) = SettingsCodec.withRavAnswers(chassidish, mapOf(day29 to answer))
        assertTrue(changedByRav(day29, answered("never")))
        assertFalse(changedByRav(day29, answered("after-night-onset")), "the preset's own value")
        assertFalse(changedByRav(day29, answered(RAV_EACH_TIME)))
        assertFalse(
            changedByRav(
                RavQuestion.MONTHS_AFTER_A_BIRTH,
                SettingsCodec.withRavAnswers(
                    chassidish,
                    mapOf(RavQuestion.MONTHS_AFTER_A_BIRTH to RAV_NOTED),
                ),
            ),
        )
        assertEquals("never", answerInForce(day29, answered("never")))
        assertEquals("after-night-onset", answerInForce(day29, chassidish))
    }

    @Test
    fun aQuestionForTheRavAndAMissedDayThatSheIsAskedAboutAreTappable() {
        assertEquals(LineTap.RavQuestions, lineTap(StatusLine.AskRav))
        val asked = MissingBedikah(1, asked = true, LocalDate(2027, 1, 8))
        assertEquals(LineTap.AskMissing(asked), lineTap(StatusLine.BedikahMissing(asked)))
        assertEquals(null, lineTap(StatusLine.BedikahMissing(asked.copy(asked = false))))
    }
}
