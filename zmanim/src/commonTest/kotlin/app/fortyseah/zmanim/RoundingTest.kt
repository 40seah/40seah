package app.fortyseah.zmanim

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The side each time is rounded to, by the owner's decision (ADR 0126). */
class RoundingTest {
    private val minute = Instant.parse("2026-12-06T21:29:00Z")

    /** A name with what one second before [minute], the minute itself and one second after it are rounded to. */
    private fun cases(rounded: (Instant) -> Instant) = listOf(-1, 0, 1).map { rounded(minute + it.seconds) - minute }

    private val earlier = listOf(-1, 0, 0).map { it.minutes }
    private val later = listOf(0, 0, 1).map { it.minutes }

    @Test
    fun aTimeThatEndsSomethingIsRoundedEarlierAndOneThatBeginsLater() {
        val sides =
            mapOf(
                LuachZman.DAWN to earlier,
                LuachZman.MISHEYAKIR to later,
                LuachZman.LATEST_SHEMA to earlier,
                LuachZman.LATEST_SHACHARIS to earlier,
                LuachZman.LATEST_EATING_CHAMETZ to earlier,
                LuachZman.LATEST_BURNING_CHAMETZ to earlier,
                LuachZman.MIDDAY to earlier,
                LuachZman.MINCHA_GEDOLAH to later,
                LuachZman.MINCHA_KETANAH to later,
                LuachZman.PLAG_HAMINCHA to later,
                LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS to later,
                LuachZman.MIDNIGHT to earlier,
                LuachZman.EARLIEST_KIDDUSH_LEVANA to later,
                LuachZman.LATEST_KIDDUSH_LEVANA to earlier,
            )
        assertEquals(
            sides,
            LuachZman.entries.associateWith { zman ->
                cases { LuachTime(zman, zman.shitos[0], it).at!! }
            },
        )
        val calendars =
            mapOf(
                Zman.SUNRISE to later,
                Zman.CANDLE_LIGHTING to earlier,
                Zman.SUNSET to earlier,
                Zman.NIGHTFALL to later,
                Zman.HAVDALAH to later,
            )
        assertEquals(calendars, Zman.entries.associateWith { cases(it.rounded) })
    }

    @Test
    fun aMomentBefore1970IsRoundedToTheSameSides() {
        val moment = Instant.fromEpochSeconds(-61)
        assertEquals(Instant.fromEpochSeconds(-120), moment.roundedEarlier())
        assertEquals(Instant.fromEpochSeconds(-60), moment.roundedLater())
    }
}
