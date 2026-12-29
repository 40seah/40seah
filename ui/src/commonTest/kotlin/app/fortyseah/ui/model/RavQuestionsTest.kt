package app.fortyseah.ui.model

import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RavQuestionsTest {
    private val chassidish = Presets.of(PresetId.CHASSIDISH)
    private val sephardi = Presets.of(PresetId.SHULCHAN_ARUCH)
    private val day29 = RavQuestion.ONAH_BEFORE_BEINONIS

    @Test
    fun aRuleIsHerRavsWhereThePresetLeavesItToHimOrHeAnswered() {
        val sunset = SettingsCodec.ruleFor(RavQuestion.SIGHTING_AFTER_SUNSET)!!
        assertTrue(sunset.setByRav(sephardi))
        assertFalse(sunset.setByRav(chassidish))
        val answers = mapOf(RavQuestion.SIGHTING_AFTER_SUNSET to RAV_EACH_TIME)
        assertTrue(sunset.setByRav(SettingsCodec.withRavAnswers(chassidish, answers)))
    }

    @Test
    fun thePageListsWhatIsRaisedThenTheOtherOpenRulesThenHisAnswers() {
        val rme = Presets.of(PresetId.MORDECHAI_ELIYAHU)
        val answered = SettingsCodec.withRavAnswers(rme, mapOf(RavQuestion.MISSED_BEDIKAH_DAY to RAV_EACH_TIME))
        val page = ravPage(listOf(RavQuestion.SIGHTING_AFTER_SUNSET), answered)
        assertEquals(listOf(RavQuestion.SIGHTING_AFTER_SUNSET), page.raised)
        assertEquals(listOf(RavQuestion.FINDINGS_SET_A_VEST), page.others)
        assertEquals(mapOf(RavQuestion.MISSED_BEDIKAH_DAY to RAV_EACH_TIME), page.answered)
        assertFalse(page.isEmpty)
    }

    @Test
    fun aQuestionWithNoRuleIsListedOnlyOnceItIsRaised() {
        // Chassidish leaves Yom Tov for a visitor to her rav, and no rule.
        assertTrue(RavQuestion.YOM_TOV_FOR_A_VISITOR in chassidish.leftToRav)
        assertTrue(ravPage(emptyList(), chassidish).isEmpty)
        assertFalse(ravPage(listOf(RavQuestion.YOM_TOV_FOR_A_VISITOR), chassidish).isEmpty)
    }

    @Test
    fun onlyAnAnswerThatChangesTheRuleIsMarkedChanged() {
        fun answered(answer: String) = SettingsCodec.withRavAnswers(chassidish, mapOf(day29 to answer))
        assertTrue(changedByRav(day29, answered("always")))
        assertFalse(changedByRav(day29, answered("never")), "the preset's own value")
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
        assertEquals("always", answerInForce(day29, answered("always")))
        assertEquals("never", answerInForce(day29, chassidish))
    }

    @Test
    fun aMissedDayThatSheIsAskedAboutIsTappable() {
        val asked = MissingBedikah(1, asked = true, LocalDate(2027, 1, 8))
        assertEquals(asked, askedAbout(StatusLine.BedikahMissing(asked)))
        assertEquals(null, askedAbout(StatusLine.BedikahMissing(asked.copy(asked = false))))
    }
}
