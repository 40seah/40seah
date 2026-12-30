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
    /** What it is stored by; it never changes, or what was chosen is lost. */
    val key: String,
    private val exact: (DayZmanim) -> Instant?,
) {
    /** Most poskim, the Shulchan Aruch among them. */
    NIGHTFALL("nightfall", DayZmanim::nightfall),

    /** The practice of the Chazon Ish. */
    TWENTY_MINUTES_AFTER_SUNSET("20-minutes", { it.seenSunset?.plus(CHAZON_ISH_MINUTES.minutes) }),

    /** The practice of the Gra. */
    SUNSET("sunset", DayZmanim::seenSunset),
    ;

    /** This time on [day], to the minute after, as it permits; null where the sun gives none. */
    fun on(day: DayZmanim): Instant? = exact(day)?.roundedLater()
}

/** As [ChanukahLighting.TWENTY_MINUTES_AFTER_SUNSET] says. */
const val CHAZON_ISH_MINUTES = 20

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

/** When the Omer is counted on the night that begins on [evening], from nightfall (Orach Chaim 489:1-2); null on others. */
fun HalachicClock.omerCountedOn(
    evening: LocalDate,
    place: Place,
    dawn: Shita,
): ToldSpan? {
    val day = calendarDayOfNightAfter(evening, place)
    if (day.omer == null) return null
    val from = Zman.NIGHTFALL.on(sunDay(evening, place).times)
    return ToldSpan(from, from?.let { nightEndOf(day.date, place, dawn, it) })
}

/** What an evening of Chanukah's candles go by. */
enum class ChanukahEvening {
    /** They are lit before the candles of Shabbos (Orach Chaim 679:1; as [ChanukahLighting], p. 659). */
    BEFORE_SHABBOS,

    /** They are never lit before Shabbos ends. */
    AFTER_SHABBOS,

    /** By the user's [ChanukahLighting] alone. */
    WEEKDAY,
}

/** The candles of one night of Chanukah, lit [at] a time to the minute, or null where the sun gives no such time. */
data class ChanukahCandles(
    val evening: ChanukahEvening,
    val at: Instant?,
)

/** The candles lit for the night of Chanukah that begins on [evening]; null on other nights. */
fun HalachicClock.chanukahLitOn(
    evening: LocalDate,
    place: Place,
    lighting: ChanukahLighting,
): ChanukahCandles? {
    if (calendarDayOfNightAfter(evening, place).dayOfChanukah == null) return null
    val times = sunDay(evening, place).times
    val chosen = lighting.on(times)
    return when {
        lightsCandlesBeforeSunsetOn(evening, place) -> {
            ChanukahCandles(ChanukahEvening.BEFORE_SHABBOS, Zman.CANDLE_LIGHTING.on(times))
        }

        restDayEndingOn(evening, place) != null -> {
            val end = Zman.HAVDALAH.on(times)
            ChanukahCandles(ChanukahEvening.AFTER_SHABBOS, chosen?.let { end?.coerceAtLeast(it) })
        }

        else -> {
            ChanukahCandles(ChanukahEvening.WEEKDAY, chosen)
        }
    }
}

/**
 * The time of Kiddush Levana in the Hebrew month of [date], by a shita for each end. By day, which is from [dawn], a
 * beginning waits for nightfall, null without one, and an end goes back to dawn, or to the nightfall after it.
 */
fun HalachicClock.kiddushLevanaIn(
    date: LocalDate,
    place: Place,
    earliest: Shita,
    latest: Shita,
    dawn: Shita,
): ToldSpan =
    ToldSpan(
        kiddushLevanaAt(LuachZman.EARLIEST_KIDDUSH_LEVANA, earliest, date, place, dawn),
        kiddushLevanaAt(LuachZman.LATEST_KIDDUSH_LEVANA, latest, date, place, dawn),
    )

/** The one end of [kiddushLevanaIn] that [zman] is, by [shita], in the Hebrew month of [date]. */
internal fun HalachicClock.kiddushLevanaAt(
    zman: LuachZman,
    shita: Shita,
    date: LocalDate,
    place: Place,
    dawn: Shita,
): Instant? {
    val month = hebrewMonthDays(date)
    // Far west of Yerushalayim it can begin on the first night, which is still the civil day before the month.
    val days = month.start.eveningBefore()..month.endInclusive
    val at = days.firstNotNullOfOrNull { KosherZmanim(rules).momentOf(shita, it, place) } ?: return null
    val day = dayAround(at, place, dawn) ?: return zman.rounded(at)
    return (if (zman == LuachZman.EARLIEST_KIDDUSH_LEVANA) day.second else day.first)?.let(zman.rounded)
}

/**
 * A day of the Hebrew month whose [kiddushLevanaAt] is on the civil [date], which the next month's beginning can be as
 * the evening before it; null when neither month's is.
 */
internal fun HalachicClock.monthOfKiddushLevana(
    zman: LuachZman,
    shita: Shita,
    date: LocalDate,
    place: Place,
    dawn: Shita,
): LocalDate? =
    listOf(date, date.dayOfNightAfter()).firstOrNull { month ->
        kiddushLevanaAt(zman, shita, month, place, dawn)?.let(place::dateOf) == date
    }

/**
 * [HalachicClock.luach] by what the [sun] does that day (ADR 0127), with no time made up: Kiddush Levana is on the date
 * [kiddushLevanaIn] has it, by the [chosen] dawn, and the times of Erev Pesach are listed on it also where they do not come.
 */
fun HalachicClock.luachBySun(
    sun: SunDay,
    place: Place,
    chosen: Map<LuachZman, List<Shita>>,
): List<LuachTime> {
    val date = sun.times.date
    val listed = LuachZman.entries.filter { !it.isOccasional || calendarDay(date, place).isErevPesach }.toSet()

    fun timeOf(
        zman: LuachZman,
        shita: Shita,
    ): LuachTime? =
        if (shita.isOfTheMoon) {
            monthOfKiddushLevana(zman, shita, date, place, dawnOf(chosen))?.let {
                LuachTime(zman, shita, kiddushLevanaAt(zman, shita, it, place, dawnOf(chosen)))
            }
        } else if (zman in listed) {
            LuachTime(zman, shita, KosherZmanim(rules).momentOf(shita, date, place).takeIf { sun.gives(zman) })
        } else {
            null
        }
    return LuachZman.entries.flatMap { zman -> chosen[zman].orEmpty().mapNotNull { timeOf(zman, it) } }
}

/**
 * Tzeis on [date] at [place] by [shita], to the minute, for a choice among shitos; null where the sun does not reach it,
 * though a day that goes by it has it at midnight then ([HalachicClock.sunDay]).
 */
fun tzeisBySun(
    shita: Shita,
    date: LocalDate,
    place: Place,
): Instant? {
    val sun = HalachicClock(TimeRules(nightfall = TwilightRule.ByShita(shita))).sunDay(date, place)
    return Zman.NIGHTFALL.on(sun.times).takeIf { sun.kind == SunKind.ORDINARY || sun.kind == SunKind.NEVER_RISES }
}

/**
 * The [dayOf] that [instant] falls in; null at night. KosherKotlin moves a time to the night by one civil date's day,
 * and so misses one that ends after 12 AM.
 */
private fun HalachicClock.dayAround(
    instant: Instant,
    place: Place,
    dawn: Shita,
): Pair<Instant, Instant?>? {
    val today = place.dateOf(instant)
    val dates = today.eveningBefore()..today.dayOfNightAfter()
    return dates.firstNotNullOfOrNull { dayOf(it, place, instant, dawn) }
}

/**
 * The day of [date] if [instant] falls in it: from [dawn], or the nightfall before it if that is later, to
 * nightfall. Where no nightfall comes the end is null, and it is night once the sun is 16.1° down.
 */
private fun HalachicClock.dayOf(
    date: LocalDate,
    place: Place,
    instant: Instant,
    dawn: Shita,
): Pair<Instant, Instant?>? {
    val (kind, times) = sunDay(date, place)
    if (kind == SunKind.ALWAYS_DARK) return null
    val start =
        listOfNotNull(exactMorningOf(date, place, dawn), sunDay(date.eveningBefore(), place).times.nightfall)
            .maxOrNull() ?: return null
    val end = times.nightfall ?: KosherZmanim(rules).dusk(date, place) ?: return null
    return (start to times.nightfall).takeIf { instant > start && instant < end }
}

/** The shita dawn goes by where the user's own are the [chosen]: the luach's first while it is off. */
internal fun dawnOf(chosen: Map<LuachZman, List<Shita>>): Shita = chosen[LuachZman.DAWN]?.firstOrNull() ?: FIRST_DAWN

/** Dawn by [shita], or the clock's own where the sun stays above it, which counts from sunrise: null without one. */
internal fun HalachicClock.dawnOn(
    date: LocalDate,
    place: Place,
    shita: Shita,
): Instant? = exactDawnOn(date, place, shita)?.let(LuachZman.DAWN.rounded)

/**
 * When the night before [date]'s day ends by the dawn of [shita]. One in minutes counts from sunrise, and where the sun
 * does not rise the clock's own dawn, by degrees, stands in: there is still a night, though a fast has no beginning.
 */
internal fun HalachicClock.morningOf(
    date: LocalDate,
    place: Place,
    shita: Shita,
): Instant? = exactMorningOf(date, place, shita)?.let(LuachZman.DAWN.rounded)

/**
 * When the night that began at [nightfall], before [date]'s day, ends: at [dawn], or at netz where it is so short that
 * dawn by minutes comes before nightfall.
 */
internal fun HalachicClock.nightEndOf(
    date: LocalDate,
    place: Place,
    dawn: Shita,
    nightfall: Instant,
): Instant? {
    val sunrise = sunDay(date, place).takeIf { it.gives(Zman.SUNRISE) }?.let { Zman.SUNRISE.on(it.times) }
    return listOf(morningOf(date, place, dawn), sunrise).firstOrNull { it != null && it > nightfall }
}

private fun HalachicClock.exactMorningOf(
    date: LocalDate,
    place: Place,
    shita: Shita,
): Instant? = exactDawnOn(date, place, shita) ?: sunDay(date, place).times.dawn

private fun HalachicClock.exactDawnOn(
    date: LocalDate,
    place: Place,
    shita: Shita,
): Instant? {
    val day = sunDay(date, place)
    if (day.kind == SunKind.ALWAYS_DARK) return null
    return KosherZmanim(rules).momentOf(shita, date, place)
        ?: day.times.sunrise?.let { boundaries(date, place).dawn }
}
