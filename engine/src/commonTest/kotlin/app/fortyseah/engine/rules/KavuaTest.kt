package app.fortyseah.engine.rules

import app.fortyseah.engine.time.plusDays
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Veses kavua as suggestions the user accepts or ignores, every kind, and the per-kavua onah beinonis switch. */
class KavuaTest {
    private val confirmAll = customVestos { it.copy(kavuaActivation = KavuaActivation.CONFIRM_ALL) }

    /** Four sightings 28 days apart (three equal intervals), all by day: a haflagah of 28 set on 25 March. */
    private fun every28Days() =
        History().apply {
            sightings("10:00", "2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25")
        }

    private fun Timeline.suggestion(kind: KavuaKind) = kavuaSuggestions.single { it.kind == kind }

    @Test
    fun aSimpleHaflagahIsSetByItselfAndOfferedNothing() {
        val t = every28Days().timeline("2027-04-01", "2027-04-30")
        assertEquals(listOf(KavuaKind.HAFLAGAH), t.kavuahs.map { it.pattern.kind })
        assertTrue(t.kavuahs.single().automatic)
        assertTrue(t.kavuahs.single().cancelsOnahBeinonis)
        assertEquals(listOf("kavua-haflagah28"), t.onah("day of 2027-04-21")!!.kinds())
        // The day-of-week twin of a fixed haflagah is not offered.
        assertTrue(t.kavuaSuggestions.isEmpty(), "${t.kavuaSuggestions}")
    }

    @Test
    fun withConfirmAllAPatternIsOnlyASuggestionUntilAccepted() {
        val h = every28Days()
        val before = h.timeline("2027-04-01", "2027-04-30", confirmAll)
        assertTrue(before.kavuahs.isEmpty())
        val haflagah = before.suggestion(KavuaKind.HAFLAGAH)
        assertEquals(listOf("sighting-1", "sighting-2", "sighting-3", "sighting-4"), haflagah.sightingIds)
        assertEquals(4, before.suggestion(KavuaKind.DAY_OF_WEEK).value)
        // Not a kavua yet: the ordinary haflagah and onah beinonis are kept.
        assertEquals(listOf("haflagah28"), before.onah("day of 2027-04-21")!!.kinds())
        assertTrue("beinonis30" in before.onah("day of 2027-04-23")!!.kinds())

        h.decide(haflagah, KavuaChoice.ACCEPTED)
        val after = h.timeline("2027-04-01", "2027-04-30", confirmAll)
        assertEquals(listOf("kavua-haflagah28"), after.onah("day of 2027-04-21")!!.kinds())
        assertFalse(after.kavuahs.single().automatic)
        assertTrue("beinonis30" !in after.onah("day of 2027-04-23")?.kinds().orEmpty(), "a kavua cancels onah beinonis")
        // Its day-of-week twin adds nothing once the haflagah is accepted.
        assertTrue(after.kavuaSuggestions.isEmpty())
    }

    @Test
    fun anIgnoredPatternIsNotOfferedAgainAndAnIgnoredSimpleOneIsNotSet() {
        val h = every28Days()
        val haflagah = h.timeline("2027-04-01", "2027-04-30", confirmAll).suggestion(KavuaKind.HAFLAGAH)
        h.decide(haflagah, KavuaChoice.IGNORED)
        assertTrue(h.timeline("2027-04-01", "2027-04-30", confirmAll).kavuaSuggestions.none { it == haflagah })
        val standard = h.timeline("2027-04-01", "2027-04-30")
        assertTrue(standard.kavuahs.isEmpty(), "ignoring a simple kavua stops it being set by itself")
        // A fifth matching sighting continues the same pattern, which stays ignored.
        h.sighting("2027-04-21T10:00")
        assertTrue(h.timeline("2027-05-01", "2027-05-31").kavuahs.isEmpty())
    }

    @Test
    fun eachKavuaHasItsOwnOnahBeinonisSwitch() {
        val h = every28Days()
        val haflagah = h.timeline("2027-04-01", "2027-04-30", confirmAll).suggestion(KavuaKind.HAFLAGAH)
        h.decide(haflagah, KavuaChoice.ACCEPTED, cancelsOnahBeinonis = false)
        val t = h.timeline("2027-04-01", "2027-04-30", confirmAll)
        assertFalse(t.kavuahs.single().cancelsOnahBeinonis)
        assertTrue("beinonis30" in t.onah("day of 2027-04-23")!!.kinds())
        // The setting gives the starting value for kavuahs with no switch of their own.
        val kept =
            every28Days().timeline(
                "2027-04-01",
                "2027-04-30",
                customVestos { it.copy(onahBeinonisWithKavua = true) },
            )
        assertFalse(kept.kavuahs.single().cancelsOnahBeinonis)
    }

    @Test
    fun aSightingOffTheKavuaIsFlaggedSoItsOnahBeinonisSwitchCanBeReviewed() {
        val h = every28Days()
        h.sighting("2027-04-25T10:00") // 32 days: off the pattern
        val t = h.timeline("2027-04-20", "2027-04-30")
        assertEquals(
            listOf(FlagKind.KAVUA_OFF_PATTERN),
            t.flags.map { it.kind }.filter {
                it ==
                    FlagKind.KAVUA_OFF_PATTERN
            },
        )
        assertEquals("sighting-5", t.flags.single { it.kind == FlagKind.KAVUA_OFF_PATTERN }.entryId)
    }

    @Test
    fun dilugHaflagahStepsTheInterval() {
        // Intervals of 26, 27 and 28 days: the next is 29.
        val h = History().apply { sightings("10:00", "2027-01-03", "2027-01-28", "2027-02-23", "2027-03-22") }
        val dilug = h.timeline("2027-04-01", "2027-04-30").suggestion(KavuaKind.DILUG_HAFLAGAH)
        assertEquals(26, dilug.value)
        assertEquals(1, dilug.step)
        h.decide(dilug, KavuaChoice.ACCEPTED)
        val t = h.timeline("2027-04-01", "2027-04-30")
        assertEquals(listOf("kavua-dilug-haflagah"), t.onah("day of 2027-04-19")!!.kinds())
        assertEquals(listOf("haflagah28"), t.onah("day of 2027-04-18")!!.kinds())
    }

    @Test
    fun dilugYomHachodeshStepsTheDateEachMonth() {
        val first = hebrewDay(5, LocalDate(2027, 1, 1))
        val dates = (0..2).map { monthsLater(first, it).plusDays(it) }
        val h = History().apply { sightings("10:00", *dates.map { "$it" }.toTypedArray()) }
        val dilug = h.timeline("$first", "${dates.last()}").suggestion(KavuaKind.DILUG_YOM_HACHODESH)
        assertEquals(5, dilug.value)
        assertEquals(1, dilug.step)
        h.decide(dilug, KavuaChoice.ACCEPTED)
        val next = monthsLater(dates.last(), 1).plusDays(1) // the 8th of the next month
        val t = h.timeline("$next", "$next")
        assertEquals(listOf("kavua-dilug-hachodesh"), t.onah("day of $next")!!.kinds())
    }

    @Test
    fun sirugIsTheSameDateEverySecondMonth() {
        val first = hebrewDay(10, LocalDate(2027, 1, 1))
        val dates = (0..2).map { monthsLater(first, it * 2) }
        val h = History().apply { sightings("10:00", *dates.map { "$it" }.toTypedArray()) }
        val sirug = h.timeline("$first", "${dates.last()}").suggestion(KavuaKind.SIRUG)
        assertEquals(10, sirug.value)
        h.decide(sirug, KavuaChoice.ACCEPTED)
        val next = monthsLater(dates.last(), 2)
        val skipped = monthsLater(dates.last(), 1)
        val t = h.timeline("$skipped", "$next")
        assertTrue("kavua-sirug" in t.onah("day of $next")!!.kinds())
        assertTrue(
            t
                .onah("day of $skipped")
                ?.kinds()
                .orEmpty()
                .none { it == "kavua-sirug" },
        )
    }

    @Test
    fun aSightingThatDoesNotCountForKavuaIsLeftOutOfPatterns() {
        val h = History()
        h.sighting("2027-01-03T10:00")
        h.sighting("2027-01-30T10:00")
        h.entries +=
            h.entries
                .last()
                .copy(id = "x")
                .let { it.copy(at = h.at("2027-02-26T10:00"), countsForKavua = false) }
        h.sighting("2027-03-25T10:00")
        assertTrue(h.timeline("2027-04-01", "2027-04-30").kavuahs.isEmpty())
    }

    @Test
    fun aSightingThatDoesNotCountForVestosStillBeginsNiddahButSetsNoVeses() {
        val h = History()
        h.sighting("2027-01-03T10:00", countsForVestos = false)
        val t = h.timeline("2027-01-03", "2027-02-28")
        assertEquals(PeriodKind.NIDDAH, t.periods.last().kind)
        assertTrue(t.onahs.isEmpty())
    }

    @Test
    fun noKavuaWhenTurnedOffAndNoSuggestionsWhenNotWanted() {
        val off = every28Days().timeline("2027-04-01", "2027-04-30", customVestos { it.copy(vesesKavua = false) })
        assertTrue(off.kavuahs.isEmpty() && off.kavuaSuggestions.isEmpty())
        val quiet =
            every28Days().timeline(
                "2027-04-01",
                "2027-04-30",
                customVestos { it.copy(kavuaActivation = KavuaActivation.CONFIRM_ALL, suggestKavua = false) },
            )
        assertTrue(quiet.kavuaSuggestions.isEmpty())
    }

    @Test
    fun aPatternKeyIsStableAsTheRunGrows() {
        val h = every28Days()
        val key = h.timeline("2027-04-01", "2027-04-30", confirmAll).suggestion(KavuaKind.HAFLAGAH).key
        h.sighting("2027-04-21T10:00")
        assertEquals(key, h.timeline("2027-05-01", "2027-05-31", confirmAll).suggestion(KavuaKind.HAFLAGAH).key)
    }
}
