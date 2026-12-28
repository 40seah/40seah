package app.fortyseah.zmanim

import app.fortyseah.places.Place
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** From when until when something is kept or may be done, each to the minute on its strict side (ADR 0126). */
data class ToldSpan(
    /** Null, as [until] is, where the sun gives no such time. */
    val from: Instant?,
    val until: Instant?,
)

/** When Chanukah candles are lit on a weekday (Yisroel Vehazmanim vol. 1, siman 55, pp. 642-649). */
enum class ChanukahLighting(
    internal val on: (DayZmanim) -> Instant?,
) {
    /** Most poskim, the Shulchan Aruch among them. */
    NIGHTFALL(DayZmanim::nightfall),

    /** The practice of the Chazon Ish. */
    TWENTY_MINUTES_AFTER_SUNSET({ it.sunset?.plus(CHAZON_ISH_MINUTES.minutes) }),

    /** The practice of the Gra. */
    SUNSET(DayZmanim::sunset),
}

/** As [ChanukahLighting.TWENTY_MINUTES_AFTER_SUNSET] says. */
private const val CHAZON_ISH_MINUTES = 20

/**
 * The fast on [date] at [place], from [dawn], or Tisha B'Av's from sunset, to nightfall; null on other days, and on Yom
 * Kippur, whose times are a Yom Tov's.
 */
fun HalachicClock.fastOn(
    date: LocalDate,
    place: Place,
    dawn: Shita,
): ToldSpan? {
    val day = calendarDay(date, place)
    if (!day.isFast || day.isYomKippur) return null
    return ToldSpan(
        if (day.isTishaBav) Zman.SUNSET.on(sunDay(date.eveningBefore(), place).times) else dawnOn(date, place, dawn),
        Zman.NIGHTFALL.on(sunDay(date, place).times),
    )
}

/** When the Omer is counted on the night that begins on [evening]: from nightfall to [dawn]; null on other nights. */
fun HalachicClock.omerCountedOn(
    evening: LocalDate,
    place: Place,
    dawn: Shita,
): ToldSpan? {
    val day = evening.dayOfNightAfter()
    if (calendarDay(day, place).omer == null) return null
    return ToldSpan(Zman.NIGHTFALL.on(sunDay(evening, place).times), dawnOn(day, place, dawn))
}

/**
 * When candles are lit for the night of Chanukah that begins on [evening], to the minute; null on other nights, and where
 * the sun gives no such time. After Shabbos that is never before it ends (as [ChanukahLighting], p. 659).
 */
fun HalachicClock.chanukahLitOn(
    evening: LocalDate,
    place: Place,
    lighting: ChanukahLighting,
): Instant? {
    if (calendarDay(evening.dayOfNightAfter(), place).dayOfChanukah == null) return null
    val times = sunDay(evening, place).times
    // On Friday they are lit before the Shabbos candles.
    if (lightsCandlesBeforeSunsetOn(evening, place)) return Zman.CANDLE_LIGHTING.on(times)
    val chosen = lighting.on(times)?.roundedLater()
    if (restDayEndingOn(evening, place) == null) return chosen
    return chosen?.let { Zman.HAVDALAH.on(times)?.coerceAtLeast(it) }
}

/** The time of Kiddush Levana in the Hebrew month of [date] at [place], by a shita for each end. */
fun HalachicClock.kiddushLevanaIn(
    date: LocalDate,
    place: Place,
    earliest: Shita,
    latest: Shita,
): ToldSpan {
    val month = hebrewMonthDays(date)

    fun of(
        zman: LuachZman,
        shita: Shita,
    ) = (month.start..month.endInclusive).firstNotNullOfOrNull {
        luach(it, place, mapOf(zman to listOf(shita))).singleOrNull()?.at
    }
    return ToldSpan(of(LuachZman.EARLIEST_KIDDUSH_LEVANA, earliest), of(LuachZman.LATEST_KIDDUSH_LEVANA, latest))
}

/** Dawn by [shita], or the clock's own where the sun stays above it, which counts from sunrise: null without one. */
private fun HalachicClock.dawnOn(
    date: LocalDate,
    place: Place,
    shita: Shita,
): Instant? =
    luach(date, place, mapOf(LuachZman.DAWN to listOf(shita))).single().at
        ?: sunDay(date, place).times.sunrise?.let { boundaries(date, place).dawn.roundedEarlier() }
