package app.fortyseah.ui.model

import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.OrZaruaBeforeBeinonis
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.customVestos
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RavQuestionsTest {
    private val chassidish = Presets.of(PresetId.CHASSIDISH)
    private val day29 = RavQuestion.ONAH_BEFORE_BEINONIS

    @Test
    fun aRuleIsHerRavsOnlyWhereHeAnswered() {
        val sunset = SettingsCodec.ruleFor(RavQuestion.SIGHTING_AFTER_SUNSET)!!
        PresetId.bases.forEach { assertFalse(sunset.setByRav(Presets.of(it)), it.key) }
        assertTrue(sunset.setByRav(askedEachTime(RavQuestion.SIGHTING_AFTER_SUNSET)))
    }

    @Test
    fun onlyAnAnswerThatChangesTheRuleIsMarkedChanged() {
        fun answered(answer: String) = SettingsCodec.withRavAnswers(chassidish, mapOf(day29 to answer))
        assertTrue(changedByRav(day29, answered("always")))
        assertFalse(changedByRav(day29, answered("never")), "the preset's own value")
        // Asked each time the stricter side stands, which is not Chassidish's own but is General Ashkenazi's.
        assertTrue(changedByRav(day29, askedEachTime(day29)))
        val always = customVestos { it.copy(orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.ALWAYS) }
        assertFalse(changedByRav(day29, askedEachTime(day29, always)), "a stricter value of her own")
        val never =
            customVestos(PresetId.MORDECHAI_ELIYAHU) { it.copy(orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.NEVER) }
        assertTrue(changedByRav(day29, askedEachTime(day29, never)), "over a more lenient value of her own")
        assertFalse(changedByRav(day29, askedEachTime(day29, PresetId.GENERAL_ASHKENAZI)))
        val missed = RavQuestion.MISSED_BEDIKAH_DAY
        assertTrue(changedByRav(missed, askedEachTime(missed, PresetId.MORDECHAI_ELIYAHU)))
        assertFalse(changedByRav(missed, askedEachTime(missed, PresetId.GENERAL_ASHKENAZI)))
        val months = RavQuestion.MONTHS_AFTER_A_BIRTH
        assertFalse(changedByRav(months, SettingsCodec.withRavAnswers(chassidish, mapOf(months to RAV_NOTED))))
    }

    @Test
    fun aMissedDayThatSheIsAskedAboutIsTappable() {
        val asked = MissingBedikah(1, asked = true, LocalDate(2027, 1, 8))
        assertEquals(asked, askedAbout(StatusLine.BedikahMissing(asked)))
        assertEquals(null, askedAbout(StatusLine.BedikahMissing(asked.copy(asked = false))))
    }
}
