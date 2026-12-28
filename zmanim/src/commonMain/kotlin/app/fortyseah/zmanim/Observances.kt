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
    /** What it is stored by; it never changes, or what he chose is lost. */
    val key: String,
    private val exact: (DayZmanim) -> Instant?,
) {
    /** Most poskim, the Shulchan Aruch among them. */
    NIGHTFALL("nightfall", DayZmanim::nightfall),

    /** The practice of the Chazon Ish. */
    TWENTY_MINUTES_AFTER_SUNSET("20-minutes", { it.sunset?.plus(CHAZON_ISH_MINUTES.minutes) }),

    /** The practice of the Gra. */
    SUNSET("sunset", DayZmanim::sunset),
    ;

    /** This time on [day], to the minute after, as it permits; null where the sun gives none. */
    fun on(day: DayZmanim): Instant? = exact(day)?.roundedLater()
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
): ToldSpan =
    ToldSpan(
        kiddushLevanaAt(LuachZman.EARLIEST_KIDDUSH_LEVANA, earliest, date, place),
        kiddushLevanaAt(LuachZman.LATEST_KIDDUSH_LEVANA, latest, date, place),
    )

/** The one end of [kiddushLevanaIn] that [zman] is, by [shita]. */
private fun HalachicClock.kiddushLevanaAt(
    zman: LuachZman,
    shita: Shita,
    date: LocalDate,
    place: Place,
): Instant? {
    val month = hebrewMonthDays(date)
    // Far west of Yerushalayim it can begin on the first night, which is still the civil day before the month.
    val days = month.start.eveningBefore()..month.endInclusive
    val at = days.firstNotNullOfOrNull { KosherZmanim(rules).momentOf(shita, it, place) } ?: return null
    val day = dayAround(at, place) ?: return zman.rounded(at)
    return (if (zman == LuachZman.EARLIEST_KIDDUSH_LEVANA) day.second else day.first)?.let(zman.rounded)
}

/**
 * [HalachicClock.luach] by what the [sun] does that day (ADR 0127), with no time made up: Kiddush Levana is on the date
 * [kiddushLevanaIn] has it, and the times of Erev Pesach are listed on it also where they do not come.
 */
fun HalachicClock.luachBySun(
    sun: SunDay,
    place: Place,
    chosen: Map<LuachZman, List<Shita>>,
): List<LuachTime> {
    val date = sun.times.date
    val listed = LuachZman.entries.filter { !it.occasional || calendarDay(date, place).isErevPesach }.toSet()
    // The next month's can begin on the evening before it.
    val months = listOf(date, date.dayOfNightAfter())

    fun timeOf(
        zman: LuachZman,
        shita: Shita,
    ): LuachTime? =
        if (shita.isOfTheMoon) {
            months
                .firstNotNullOfOrNull { month ->
                    kiddushLevanaAt(zman, shita, month, place)?.takeIf { place.dateOf(it) == date }
                }?.let { LuachTime(zman, shita, it) }
        } else if (zman in listed) {
            LuachTime(zman, shita, KosherZmanim(rules).momentOf(shita, date, place).takeIf { sun.gives(zman) })
        } else {
            null
        }
    return LuachZman.entries.flatMap { zman -> chosen[zman].orEmpty().mapNotNull { timeOf(zman, it) } }
}

/** Tzeis on [date] at [place] by [shita], to the minute, by what the sun does that day; null where it does not come. */
fun tzeisBySun(
    shita: Shita,
    date: LocalDate,
    place: Place,
): Instant? {
    val sun = HalachicClock(TimeRules(nightfall = TwilightRule.ByShita(shita))).sunDay(date, place)
    return Zman.NIGHTFALL.on(sun.times)?.takeIf { sun.gives(Zman.NIGHTFALL) }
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
 * nightfall. Where no nightfall comes the end is null, and it is night once the sun is 16.1° down.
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
