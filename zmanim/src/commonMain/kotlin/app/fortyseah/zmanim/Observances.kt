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
    private val exact: (DayZmanim) -> Instant?,
) {
    /** Most poskim, the Shulchan Aruch among them. */
    NIGHTFALL(DayZmanim::nightfall),

    /** The practice of the Chazon Ish. */
    TWENTY_MINUTES_AFTER_SUNSET({ it.sunset?.plus(CHAZON_ISH_MINUTES.minutes) }),

    /** The practice of the Gra. */
    SUNSET(DayZmanim::sunset),
    ;

    /** This time on [day], to the minute after, as it permits; null where the sun gives none. */
    internal fun on(day: DayZmanim): Instant? = exact(day)?.roundedLater()
}

/** As [ChanukahLighting.TWENTY_MINUTES_AFTER_SUNSET] says. */
private const val CHAZON_ISH_MINUTES = 20

/**
 * The fast on [date], from [dawn] to nightfall (Orach Chaim 564:1, 562:1), Tisha B'Av's from sunset (553:2); null on
 * other days, and on Yom Kippur, whose times are a Yom Tov's.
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

/**
 * When the Omer is counted on the night that begins on [evening], from nightfall (Orach Chaim 489:1-2) to [dawn]; null
 * on other nights. It has no end on a night so short that dawn by minutes comes before nightfall.
 */
fun HalachicClock.omerCountedOn(
    evening: LocalDate,
    place: Place,
    dawn: Shita,
): ToldSpan? {
    val day = calendarDayOfNightAfter(evening, place)
    if (day.omer == null) return null
    val from = Zman.NIGHTFALL.on(sunDay(evening, place).times)
    return ToldSpan(from, dawnOn(day.date, place, dawn)?.takeIf { from == null || it > from })
}

/**
 * When candles are lit for the night of Chanukah that begins on [evening], to the minute; null on other nights, and
 * where the sun gives no such time. After Shabbos that is never before it ends (as [ChanukahLighting], p. 659).
 */
fun HalachicClock.chanukahLitOn(
    evening: LocalDate,
    place: Place,
    lighting: ChanukahLighting,
): Instant? {
    if (calendarDayOfNightAfter(evening, place).dayOfChanukah == null) return null
    val times = sunDay(evening, place).times
    // On Friday they are lit before the Shabbos candles (Orach Chaim 679:1).
    if (lightsCandlesBeforeSunsetOn(evening, place)) return Zman.CANDLE_LIGHTING.on(times)
    val chosen = lighting.on(times)
    if (restDayEndingOn(evening, place) == null) return chosen
    return chosen?.let { Zman.HAVDALAH.on(times)?.coerceAtLeast(it) }
}

/**
 * The time of Kiddush Levana in the Hebrew month of [date], by a shita for each end: a beginning that falls by
 * day waits for nightfall, null without one, and an end that falls by day goes back to the night before.
 */
fun HalachicClock.kiddushLevanaIn(
    date: LocalDate,
    place: Place,
    earliest: Shita,
    latest: Shita,
): ToldSpan {
    val month = hebrewMonthDays(date)
    // Far west of Yerushalayim it can begin on the first night, which is still the civil day before the month.
    val days = month.start.eveningBefore()..month.endInclusive

    fun momentOf(shita: Shita) = days.firstNotNullOfOrNull { KosherZmanim(rules).momentOf(shita, it, place) }
    val from = momentOf(earliest)?.let { at -> dayAround(at, place).let { day -> if (day == null) at else day.second } }
    val until = momentOf(latest)?.let { at -> dayAround(at, place)?.first ?: at }
    return ToldSpan(
        from?.let(LuachZman.EARLIEST_KIDDUSH_LEVANA.rounded),
        until?.let(LuachZman.LATEST_KIDDUSH_LEVANA.rounded),
    )
}

/**
 * The [dayOf] that [instant] falls in; null at night. KosherKotlin moves a time to the night by one civil date's day,
 * and so misses one that ends after 12 AM.
 */
private fun HalachicClock.dayAround(
    instant: Instant,
    place: Place,
): Pair<Instant, Instant?>? {
    val today = place.dateOf(instant)
    val dates = today.eveningBefore()..today.dayOfNightAfter()
    return dates.firstNotNullOfOrNull { dayOf(it, place, instant) }
}

/**
 * The day of [date] if [instant] falls in it: from the clock's dawn, or the nightfall before it if that is later, to
 * nightfall. Where no nightfall comes the end is null, and it is night once the sun is as far down as at dawn.
 */
private fun HalachicClock.dayOf(
    date: LocalDate,
    place: Place,
    instant: Instant,
): Pair<Instant, Instant?>? {
    val (kind, times) = sunDay(date, place)
    if (kind == SunKind.ALWAYS_DARK) return null
    // The clock's dawn counts from sunrise where it is not by degrees, and it makes one up without a sunrise.
    val dawn = if (times.sunrise == null) times.dawn else boundaries(date, place).dawn
    val start = listOfNotNull(dawn, sunDay(date.eveningBefore(), place).times.nightfall).maxOrNull() ?: return null
    val end = times.nightfall ?: KosherZmanim(rules).dusk(date, place) ?: return null
    return (start to times.nightfall).takeIf { instant > start && instant < end }
}

/** Dawn by [shita], or the clock's own where the sun stays above it, which counts from sunrise: null without one. */
private fun HalachicClock.dawnOn(
    date: LocalDate,
    place: Place,
    shita: Shita,
): Instant? {
    val day = sunDay(date, place)
    if (day.kind == SunKind.ALWAYS_DARK) return null
    val dawn =
        KosherZmanim(rules).momentOf(shita, date, place)
            ?: day.times.sunrise?.let { boundaries(date, place).dawn }
    return dawn?.let(LuachZman.DAWN.rounded)
}
