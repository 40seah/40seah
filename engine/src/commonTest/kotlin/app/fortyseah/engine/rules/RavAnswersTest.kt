package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.customSeparation
import app.fortyseah.testing.customVestos
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Her rav's answers to the questions once left to him. Synthetic histories. */
class RavAnswersTest {
    private val chassidish = Presets.of(PresetId.CHASSIDISH)
    private val generalSephardi = Presets.of(PresetId.SHULCHAN_ARUCH)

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
    fun anAnswerSetsItsRuleOverANamedPresetAndOnlyEachTimeRaisesTheQuestion() {
        // Synthetic: seen ten minutes after sunset.
        val seen = LocalDate(2027, 1, 3)
        val h = History().apply { sightingAfterSunset(seen, 10) }

        fun answered(value: String) =
            SettingsCodec.withRavAnswers(generalSephardi, mapOf(RavQuestion.SIGHTING_AFTER_SUNSET to value))

        fun earliestHefsek(settings: HalachicSettings) =
            h.timeline(settings, seen, seen.plusDays(7)).run { cycles.single().earliestHefsekDate to ravQuestions() }
        assertEquals(LocalDate(2027, 1, 7) to emptyList(), earliestHefsek(generalSephardi))
        val question = listOf(RavQuestion.SIGHTING_AFTER_SUNSET)
        assertEquals(LocalDate(2027, 1, 7) to question, earliestHefsek(answered(RAV_EACH_TIME)))
        val earlier = answered("earlier-day")
        assertEquals(PresetId.SHULCHAN_ARUCH, earlier.preset)
        assertEquals(SightingAfterSunset.EARLIER_DAY, earlier.separation.sightingAfterSunset)
        assertEquals(LocalDate(2027, 1, 6) to emptyList(), earliestHefsek(earlier))
        val kept = answered("later-day")
        assertEquals(generalSephardi.separation, kept.separation)
        assertEquals(LocalDate(2027, 1, 7) to emptyList(), earliestHefsek(kept))
    }

    @Test
    fun aRuleHeAnsweredNeverCountsAsOneSheChanged() {
        for (question in RavQuestion.entries) {
            for ((base, answer) in PresetId.bases.flatMap { b -> SettingsCodec.answersTo(question).map { b to it } }) {
                val once = SettingsCodec.withRavAnswers(Presets.custom(base), mapOf(question to answer))
                assertEquals(once, SettingsCodec.withRavAnswers(once, once.ravAnswers))
                val rows = SettingsCodec.rows(once) - SettingsCodec.PRESET - SettingsCodec.BASE
                assertEquals(emptyMap(), rows.filterValues { it != null }, "$question, $answer, over $base")
            }
        }
    }

    @Test
    fun hisAnswerStaysWhereTheMinhagNowRulesOnItsOwn() {
        // An answer she entered while the question was open still sets its rule.
        val kept =
            SettingsCodec.withRavAnswers(
                chassidish,
                mapOf(RavQuestion.ONAH_BEFORE_BEINONIS to "after-night-onset"),
            )
        assertEquals(OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET, kept.vestos.orZaruaBeforeBeinonis)
        assertEquals(chassidish, SettingsCodec.withRavAnswers(kept, emptyMap()).copy(vestos = chassidish.vestos))
    }

    /** The questions that once had only a notice, with the way the app had then. */
    private val withoutARuleThen =
        mapOf(
            RavQuestion.MONTHS_AFTER_A_BIRTH to "leap-month-counted",
            RavQuestion.LONG_CYCLES_AFTER_A_PAUSE to "kept-again",
            RavQuestion.YOM_TOV_FOR_A_VISITOR to "where-she-is",
        )

    @Test
    fun theAppsWayThatHeNotedStaysWhereTheQuestionHasARuleNow() {
        // That way is no longer every minhag's.
        for ((question, way) in withoutARuleThen) {
            assertTrue(RAV_NOTED !in SettingsCodec.answersTo(question))
            for (base in PresetId.bases) {
                val noted = SettingsCodec.withRavAnswers(Presets.of(base), mapOf(question to RAV_NOTED))
                assertEquals(way, SettingsCodec.ruleFor(question)!!.value(noted), "${base.key}, $question")
                assertTrue(question !in noted.askedEachTime)
            }
        }
    }

    @Test
    fun anAnswerThatNoLongerFitsIsLeftOut() {
        val odd = SettingsCodec.withRavAnswers(chassidish, mapOf(RavQuestion.EARLY_DAWN to "no-such-option"))
        assertEquals(chassidish.time, odd.time)
        assertEquals(emptyMap(), odd.ravAnswers)
    }

    @Test
    fun askedEachTimeTheStricterSideStandsAndTheQuestionIsRaisedAgain() {
        // Asked before the minhag followed its own sefer on it: the stricter side of then stands, not the minhag's.
        // Shevat has 30 days, so no Or Zarua of yom hachodesh keeps day 29 anyway.
        val h = History().apply { sighting(nightInShevat) }
        val eachTime = askedEachTime(RavQuestion.ONAH_BEFORE_BEINONIS)
        assertEquals(
            chassidish.vestos.copy(orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET),
            eachTime.vestos,
        )
        assertEquals(
            listOf(RavQuestion.ONAH_BEFORE_BEINONIS),
            h.timeline("2027-01-09", "2027-03-31", eachTime).ravQuestions(),
        )
        assertEquals(emptyList(), h.timeline("2027-01-09", "2027-03-31").ravQuestions())
        // Of a rule with no stricter side, the minhag's own value stands.
        val open = askedEachTime(RavQuestion.SIGHTING_AFTER_SUNSET, PresetId.SHULCHAN_ARUCH)
        assertEquals(generalSephardi.separation, open.separation)
    }

    @Test
    fun askedEachTimeARuleWithAStricterSideKeepsItInEveryMinhagAndAnyOtherIsHerMinhags() {
        // The side the app kept until he answered, of the rules that a minhag has another value for now.
        val stricter =
            mapOf(
                RavQuestion.BEDIKAH_BEFORE_SUNRISE to "sunrise",
                RavQuestion.MOVED_ONTO_YOM_TOV to "moves",
                RavQuestion.EARLY_DAWN to "degrees-19-8",
                RavQuestion.FINDINGS_SET_A_VEST to "lechumra",
                RavQuestion.ONAH_BEFORE_BEINONIS to "after-night-onset",
                RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH to "lechumra",
                RavQuestion.WEEKDAY_VEST to "three-periods",
                RavQuestion.KAVUA_WITHIN_24_MONTHS to "lechumra",
                RavQuestion.UPROOTING_WITHOUT_BEDIKAH to "needs-bedikah",
            ) + withoutARuleThen
        for (base in PresetId.bases) {
            for (rule in SettingsCodec.rules) {
                val question = rule.question ?: continue
                val own = rule.value(Presets.of(base))
                // Stricter still: R. Mordechai Eliyahu's onah before day 30, and the later dawn of the Sephardim,
                // from which a bedikah counts.
                val stands =
                    if (own == "recount-unless-checked-within-5-days") {
                        "recount"
                    } else {
                        stricter[question].takeUnless { own == "always" || own == "seasonal-minutes-72" } ?: own
                    }
                assertEquals(stands, rule.value(askedEachTime(question, base)), "${base.key}, $question")
            }
        }
    }

    @Test
    fun askedEachTimeRulesOverAMoreLenientValueOfHerOwnOnCustomWhichIsNotStoredThen() {
        fun custom(own: OrZaruaBeforeBeinonis) =
            customVestos(PresetId.MORDECHAI_ELIYAHU) { it.copy(orZaruaBeforeBeinonis = own) }
        val key = "vestos.onah-before-beinonis"
        val never = custom(OrZaruaBeforeBeinonis.NEVER)
        assertEquals("never", SettingsCodec.rows(never)[key])
        val each = askedEachTime(RavQuestion.ONAH_BEFORE_BEINONIS, never)
        assertEquals(OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET, each.vestos.orZaruaBeforeBeinonis)
        assertNull(SettingsCodec.rows(each)[key])
    }

    @Test
    fun askedEachTimeAStricterValueOfHerOwnOnCustomStandsAndStaysStored() {
        val always = customVestos { it.copy(orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.ALWAYS) }
        val each = askedEachTime(RavQuestion.ONAH_BEFORE_BEINONIS, always)
        assertEquals(OrZaruaBeforeBeinonis.ALWAYS, each.vestos.orZaruaBeforeBeinonis)
        assertEquals("always", SettingsCodec.rows(each)["vestos.onah-before-beinonis"])
        // Also where the stricter side is what he would have changed another minhag's rule to.
        val recount =
            customSeparation(PresetId.GENERAL_ASHKENAZI) { it.copy(missedBedikahDay = MissedBedikahDay.RECOUNT) }
        val asked = askedEachTime(RavQuestion.MISSED_BEDIKAH_DAY, recount)
        assertEquals("recount", SettingsCodec.rows(asked)["separation.missed-bedikah-day"])
    }
}
