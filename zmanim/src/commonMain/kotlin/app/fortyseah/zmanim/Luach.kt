package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.ComprehensiveZmanimCalendar
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanAuthority
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanCalculationMethod
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanCalculationMethod.FixedLocalChatzos
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanDefinition
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanRelationship
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanType
import kotlin.math.absoluteValue
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.Instant
import io.github.kdroidfilter.kosherkotlin.Zman as LibraryZman

/** What KosherKotlin warns of in some of its times, to be told wherever one is shown or chosen. */
enum class ShitaWarning {
    /** To go by only to be stricter. */
    ONLY_STRICTER,

    /** Very early, and not to be relied on without asking a rav. */
    ASK_A_RAV,

    /** Only when there is no other way (bish'as hadchak). */
    GREAT_NEED,

    /** Not for places farther north or south than New York. */
    NEW_YORK,
}

/** One way of working out a luach time, stored by [key]; KosherKotlin gives its time and how it is measured. */
class Shita internal constructor(
    val key: String,
    /** What the library warns of in it, if anything. */
    val warning: ShitaWarning? = null,
    /** The same time moved to the night when it falls by day, from the day's dawn and nightfall: the moon's times. */
    private val atNight: ((ComprehensiveZmanimCalendar, Instant, Instant) -> Instant?)? = null,
    internal val time: (ComprehensiveZmanimCalendar) -> LibraryZman.DateBased,
) {
    /** How it is measured, for its label; null where the library does not say, such as midday. */
    val measure: Measure? by lazy { time(ComprehensiveZmanimCalendar()).definition.measure() }

    /** Kiddush Levana's, which comes once in a month. */
    internal val isOfTheMoon: Boolean get() = atNight != null

    /** When it is on [calendar]'s day, which goes from [dawn] to [nightfall]; null where it is not. */
    internal fun on(
        calendar: ComprehensiveZmanimCalendar,
        dawn: Instant,
        nightfall: Instant,
    ): Instant? = if (atNight == null) time(calendar).momentOfOccurrence else atNight(calendar, dawn, nightfall)
}

/** The luach's first dawn, which [Dawn.DEGREES_16_1] reads too. */
internal val FIRST_DAWN = Shita("16.1-degrees") { it.alos16Point1Degrees }

/**
 * The luach times, in the order of the day, each with the side it is rounded to and its shitos: only shown, so choosing
 * one changes nothing a calendar counts. The only list (ADR 0042); the times every list shows are [Zman]s.
 */
enum class LuachZman(
    override val key: String,
    override val rounded: (Instant) -> Instant,
    vararg shitos: Shita,
    /** It comes on some days only, and is not listed on the others. */
    val occasional: Boolean = false,
    /** The last time for something that a day has: who missed it by his shita may still make it by a later one. */
    val isDeadline: Boolean = false,
) : DayZman {
    DAWN(
        "dawn",
        Instant::roundedEarlier,
        FIRST_DAWN,
        Shita("72-minutes") { it.alos72Minutes },
        Shita("90-minutes") { it.alos90Minutes },
        Shita("72-seasonal-minutes") { it.alos72Zmanis },
    ),
    MISHEYAKIR(
        "misheyakir",
        Instant::roundedLater,
        Shita("11.5-degrees") { it.misheyakir11Point5Degrees },
        Shita("11-degrees") { it.misheyakir11Degrees },
        Shita("10.2-degrees") { it.misheyakir10Point2Degrees },
        Shita("7.65-degrees") { it.misheyakir7Point65Degrees },
    ),
    LATEST_SHEMA(
        "latest-shema",
        Instant::roundedEarlier,
        Shita("mga-72-minutes") { it.sofZmanShmaMGA72Minutes },
        Shita("mga-16.1-degrees") { it.sofZmanShmaMGA16Point1Degrees },
        Shita("mga-72-seasonal-minutes") { it.sofZmanShmaMGA72MinutesZmanis },
        Shita("gra") { it.sofZmanShmaGRA },
        isDeadline = true,
    ),
    LATEST_SHACHARIS(
        "latest-shacharis",
        Instant::roundedEarlier,
        Shita("mga-72-minutes") { it.sofZmanTfilaMGA72Minutes },
        Shita("mga-16.1-degrees") { it.sofZmanTfilaMGA16Point1Degrees },
        Shita("mga-72-seasonal-minutes") { it.sofZmanTfilaMGA72MinutesZmanis },
        Shita("gra") { it.sofZmanTfilaGRA },
        isDeadline = true,
    ),
    LATEST_EATING_CHAMETZ(
        "latest-eating-chametz",
        Instant::roundedEarlier,
        Shita("mga-72-minutes") { it.sofZmanAchilasChametzMGA72Minutes },
        Shita("mga-16.1-degrees") { it.sofZmanAchilasChametzMGA16Point1Degrees },
        Shita("gra") { it.sofZmanAchilasChametzGRA },
        occasional = true,
        isDeadline = true,
    ),
    LATEST_BURNING_CHAMETZ(
        "latest-burning-chametz",
        Instant::roundedEarlier,
        Shita("mga-72-minutes") { it.sofZmanBiurChametzMGA72Minutes },
        Shita("mga-16.1-degrees") { it.sofZmanBiurChametzMGA16Point1Degrees },
        Shita("gra") { it.sofZmanBiurChametzGRA },
        occasional = true,
        isDeadline = true,
    ),
    MIDDAY("midday", Instant::roundedEarlier, Shita("chatzos") { it.chatzosHayom }),
    MINCHA_GEDOLAH(
        "mincha-gedolah",
        Instant::roundedLater,
        Shita("gra") { it.minchaGedolaGRA },
        Shita("30-minutes", ShitaWarning.ONLY_STRICTER) { it.minchaGedola30Minutes },
        Shita("later-of-two") { it.minchaGedolaGRAGreaterThan30 },
    ),
    MINCHA_KETANAH(
        "mincha-ketanah",
        Instant::roundedLater,
        Shita("gra") { it.minchaKetanaGRA },
        Shita("mga-72-minutes") { it.minchaKetana72Minutes },
    ),

    // The library calls the 72 minutes deprecated only to warn that they are lechumra; it keeps them.
    @Suppress("DEPRECATION")
    PLAG_HAMINCHA(
        "plag-hamincha",
        Instant::roundedLater,
        Shita("gra") { it.plagHaminchaGRA },
        Shita("mga-72-minutes", ShitaWarning.ONLY_STRICTER) { it.plagHamincha72Minutes },
    ),
    RABBEINU_TAM_BEIN_HASHMASHOS(
        "rabbeinu-tam-bein-hashmashos",
        Instant::roundedLater,
        Shita("58.5-minutes") { it.bainHashmashosRT58Point5Minutes },
        Shita("two-stars") { it.bainHashmashosRT2Stars },
    ),
    MIDNIGHT("midnight", Instant::roundedEarlier, Shita("chatzos") { it.chatzosHalayla }),
    EARLIEST_KIDDUSH_LEVANA(
        "earliest-kiddush-levana",
        Instant::roundedLater,
        Shita("7-days", atNight = ComprehensiveZmanimCalendar::getTchilasZmanKidushLevana7Days) {
            it.tchilasZmanKidushLevana7Days
        },
        Shita("3-days", atNight = ComprehensiveZmanimCalendar::getTchilasZmanKidushLevana3Days) {
            it.tchilasZmanKidushLevana3Days
        },
        occasional = true,
    ),
    LATEST_KIDDUSH_LEVANA(
        "latest-kiddush-levana",
        Instant::roundedEarlier,
        Shita("between-moldos", atNight = ComprehensiveZmanimCalendar::getSofZmanKidushLevanaBetweenMoldos) {
            it.sofZmanKidushLevanaBetweenMoldos
        },
        Shita("15-days", atNight = ComprehensiveZmanimCalendar::getSofZmanKidushLevana15Days) {
            it.sofZmanKidushLevana15Days
        },
        occasional = true,
    ),
    ;

    val shitos: List<Shita> = shitos.toList()

    /** The shita of a time that has one alone: a switch among the settings, where more open a card; else null. */
    val only: Shita? get() = shitos.singleOrNull()
}

/** How a shita is measured, for its label. */
sealed interface Measure {
    /** The sun's depression. */
    data class Degrees(
        val degrees: Double,
    ) : Measure

    /** From sunrise or sunset. */
    data class Minutes(
        val minutes: Double,
    ) : Measure

    /** Minutes of an hour that is a twelfth of the day. */
    data class SeasonalMinutes(
        val minutes: Double,
    ) : Measure

    data class AfterMidday(
        val minutes: Double,
    ) : Measure

    data class AfterMolad(
        val days: Int,
    ) : Measure

    /** As one the library names works it out, such as the Gra, by the hours of a day from sunrise to sunset. */
    data class By(
        val authority: Authority,
    ) : Measure

    /** As [measure], but by Rav Moshe Feinstein's chatzos, the same on every day of the year. */
    data class ByFixedMidday(
        val measure: Measure,
    ) : Measure

    /** By the hours of a day from [dawn] to a nightfall found the same way. */
    data class MagenAvraham(
        val dawn: Measure,
    ) : Measure

    /** Whichever of [first] and [second] comes later that day. */
    data class LaterOf(
        val first: Measure,
        val second: Measure,
    ) : Measure
}

/** A luach time on one day by one shita. */
data class LuachTime(
    val zman: LuachZman,
    val shita: Shita,
    internal val exact: Instant?,
) {
    /** To the minute, on its zman's strict side; null where the sun does not reach that position. */
    val at: Instant? get() = exact?.let(zman.rounded)
}

/**
 * How KosherKotlin says this time is measured (it says so without working the time out), in the app's terms: by whose
 * it is where it goes by the hours of a day, and else by its measure alone, such as the Baal HaTanya's 16.9 degrees.
 */
private fun ZmanDefinition.measure(): Measure? {
    val whose = supportingAuthorities.firstOrNull()
    val fixed = whose is ZmanAuthority.AccordingTo && whose.accordingTo == ZmanAuthority.FEINSTEIN
    val named = if (whose is ZmanAuthority.AccordingTo) whose.authority else whose
    val authority = Authority.entries.firstOrNull { named != null && it.named(named) }
    val method = calculationMethod
    // The later of two times is told by both, where the second is known by the same name.
    val byBoth =
        method is ZmanCalculationMethod.LaterOf && method.zman2.supportingAuthorities == supportingAuthorities
    // Ateret Torah's tzeis goes by its name too: it is not the same minutes in Israel.
    val byName = authority == Authority.ATERET_TORAH || (type !in MEASURED_ALONE && !byBoth)
    val measure = if (authority != null && byName) Measure.By(authority) else method.measure()
    return if (fixed) measure?.let(Measure::ByFixedMidday) else measure
}

/** The times that are a measure from sunrise or sunset, whoever holds by it but Ateret Torah. */
private val MEASURED_ALONE = setOf(ZmanType.ALOS, ZmanType.MISHEYAKIR, ZmanType.TZAIS)

private fun ZmanCalculationMethod.measure(): Measure? =
    when (this) {
        // Read as it is written: a Float widened to a Double is no longer 7.65. "Before" has it less than nothing.
        is ZmanCalculationMethod.Degrees -> {
            Measure.Degrees("$degrees".toDouble().absoluteValue)
        }

        is ZmanCalculationMethod.FixedDuration -> {
            Measure.Minutes(duration.minutes)
        }

        is ZmanCalculationMethod.ZmaniyosDuration -> {
            Measure.SeasonalMinutes(duration.minutes)
        }

        is ZmanCalculationMethod.Relationship -> {
            relationship.measure()
        }

        is ZmanCalculationMethod.LaterOf -> {
            val (first, second) = listOf(zman1, zman2).map { it.measure() }
            if (first == null || second == null) null else Measure.LaterOf(first, second)
        }

        is ZmanCalculationMethod.DayDefinition -> {
            // One that ends another way has a text of its own.
            val even = dayEnd.calculationMethod.let { it == dayStart.calculationMethod || it == FixedLocalChatzos }
            dayStart.calculationMethod
                .measure()
                ?.takeIf { even }
                ?.let(Measure::MagenAvraham)
        }

        else -> {
            null
        }
    }

/**
 * A time a fixed amount before or after another, such as 72 minutes before sunrise, is measured by that amount; null
 * where that does not say it, as before midday or before one of the ways to reckon nightfall.
 */
private fun ZmanRelationship.measure(): Measure? {
    val by = calculation
    return when {
        relativeToZman != null -> {
            null
        }

        by is ZmanCalculationMethod.FixedDuration && relativeToZmanType == ZmanType.CHATZOS_HAYOM -> {
            if (by.duration.isNegative()) null else Measure.AfterMidday(by.duration.minutes)
        }

        by is ZmanCalculationMethod.FixedDuration && relativeToZmanType == ZmanType.MOLAD -> {
            Measure.AfterMolad(by.duration.inWholeDays.toInt())
        }

        else -> {
            by.measure()
        }
    }
}

/** Its minutes, whichever way it counts: the library has a time before another as less than nothing. */
private val Duration.minutes: Double get() = absoluteValue.toDouble(DurationUnit.MINUTES)
