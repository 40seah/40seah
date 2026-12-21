package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import app.fortyseah.testing.customVestos
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Her rav's answers to the open questions (ADR 0087). Synthetic histories. */
class RavAnswersTest {
    private val chassidish = Presets.of(PresetId.CHASSIDISH)

    /** Synthetic: the night of 2 Shevat 5787, in a month of 30 days. */
    private val nightInShevat = "2027-01-09T21:00"

    @Test
    fun eachQuestionSetsAtMostOneRule() {
        // A rule's question is unique, so an answer sets exactly one rule.
        val tagged = SettingsCodec.rules.mapNotNull { it.question }
        assertEquals(tagged.distinct(), tagged)
        tagged.forEach { assertEquals(it, SettingsCodec.ruleFor(it)?.question) }
    }

    @Test
    fun anAnswerSetsItsRuleOverANamedPresetAndEndsItsNotice() {
        // A night sighting keeps the day onah of day 29 by the stricter default (rav question 11). Shevat has 30 days, so
        // no Or Zarua of yom hachodesh keeps it anyway: day 29 is 7 February, yom hachodesh 9 February.
        val h = History().apply { sighting(nightInShevat) }
        assertTrue(RavQuestion.ONAH_BEFORE_BEINONIS in h.status("2027-02-07T12:00").ravQuestions)
        val never = SettingsCodec.withRavAnswers(chassidish, mapOf(RavQuestion.ONAH_BEFORE_BEINONIS to "never"))
        assertEquals(PresetId.CHASSIDISH, never.preset)
        assertEquals(OrZaruaBeforeBeinonis.NEVER, never.vestos.orZaruaBeforeBeinonis)
        assertEquals(emptyList(), h.timeline("2027-01-09", "2027-03-31", never).ravQuestions())
        // Kept: the stricter side stands, and only the notice ends.
        val kept =
            SettingsCodec.withRavAnswers(
                chassidish,
                mapOf(RavQuestion.ONAH_BEFORE_BEINONIS to "after-night-onset"),
            )
        assertEquals(chassidish.vestos, kept.vestos)
        assertEquals(emptyList(), h.timeline("2027-01-09", "2027-03-31", kept).ravQuestions())
    }

    @Test
    fun aNoticeWithNoRuleEndsWhenNoted() {
        // A birth raises the question of the 24 Hebrew months (28); noted, it is not raised again.
        val h = History().apply { add(EntryType.BIRTH, "2027-01-10T10:00") }
        assertEquals(listOf(RavQuestion.MONTHS_AFTER_A_BIRTH), h.timeline("2027-01-10", "2027-01-10").ravQuestions())
        assertNull(SettingsCodec.ruleFor(RavQuestion.MONTHS_AFTER_A_BIRTH))
        val noted = SettingsCodec.withRavAnswers(chassidish, mapOf(RavQuestion.MONTHS_AFTER_A_BIRTH to RAV_NOTED))
        assertEquals(chassidish.vestos, noted.vestos)
        assertEquals(emptyList(), h.timeline("2027-01-10", "2027-01-10", noted).ravQuestions())
    }

    @Test
    fun anAnswerThatNoLongerFitsIsLeftOutSoTheQuestionIsRaisedAgain() {
        val odd = SettingsCodec.withRavAnswers(chassidish, mapOf(RavQuestion.EARLY_DAWN to "no-such-option"))
        assertEquals(chassidish.time, odd.time)
        assertEquals(emptyMap(), odd.ravAnswers)
    }

    @Test
    fun askedEachTimeTheStricterSideStandsAndTheQuestionIsRaisedAgain() {
        val h = History().apply { sighting(nightInShevat) }
        val eachTime =
            SettingsCodec.withRavAnswers(
                chassidish,
                mapOf(RavQuestion.ONAH_BEFORE_BEINONIS to RAV_EACH_TIME),
            )
        assertEquals(chassidish.vestos, eachTime.vestos)
        assertEquals(
            listOf(RavQuestion.ONAH_BEFORE_BEINONIS),
            h.timeline("2027-01-09", "2027-03-31", eachTime).ravQuestions(),
        )
        // Asked each time, it settles nothing: a value of her own on Custom is still stored.
        val never = customVestos { it.copy(orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.NEVER) }
        assertEquals(
            "never",
            SettingsCodec.rows(never.copy(ravAnswers = eachTime.ravAnswers))["vestos.onah-before-beinonis"],
        )
    }
}
