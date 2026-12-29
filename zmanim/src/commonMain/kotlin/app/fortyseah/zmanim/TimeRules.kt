package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.ComprehensiveZmanimCalendar
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** How a time after sunset is found: a depression of the sun below the horizon, or fixed minutes after sunset. */
sealed interface TwilightRule {
    /** When the sun's center is [degrees] below the geometric horizon, as KosherJava measures it. */
    data class DegreesBelowHorizon(
        val degrees: Double,
    ) : TwilightRule {
        init {
            require(degrees > 0.0 && degrees < TimeRules.DEGREES_LIMIT) {
                "Degrees below the horizon must be more than 0 and less than ${TimeRules.DEGREES_LIMIT}"
            }
        }
    }

    /** A fixed number of clock minutes after sunset. */
    data class MinutesAfterSunset(
        val minutes: Int,
    ) : TwilightRule {
        init {
            require(minutes in TimeRules.MINUTES_AFTER_SUNSET) {
                "Minutes after sunset must be in ${TimeRules.MINUTES_AFTER_SUNSET}"
            }
        }
    }

    /** One of [TZEIS_SHITOS]. */
    data class ByShita(
        val shita: Shita,
    ) : TwilightRule
}

/** How this twilight is measured, for its label. */
val TwilightRule.measure: Measure
    get() =
        when (this) {
            is TwilightRule.DegreesBelowHorizon -> Measure.Degrees(degrees.roundToTenth())
            is TwilightRule.MinutesAfterSunset -> Measure.Minutes(minutes.toDouble())
            is TwilightRule.ByShita -> checkNotNull(shita.measure)
        }

/** What the library warns of in this twilight, if anything. */
val TwilightRule.warning: ShitaWarning? get() = (this as? TwilightRule.ByShita)?.shita?.warning

/** Rounded to a tenth, as fine as a degree setting goes. */
fun Double.roundToTenth(): Double = (this * STEPS_PER_DEGREE).roundToInt() / STEPS_PER_DEGREE

private const val DEGREES = "degrees"
private const val MINUTES = "minutes"
private const val SHITA = "shita"

/** The steps in a degree that a twilight setting goes by. */
const val STEPS_PER_DEGREE = 10.0

/** The stored form of a twilight: "minutes:72", "degrees:8.5" or "shita:8.5-degrees". */
fun encodeTwilight(rule: TwilightRule): String =
    when (rule) {
        is TwilightRule.DegreesBelowHorizon -> "$DEGREES:${rule.degrees}"
        is TwilightRule.MinutesAfterSunset -> "$MINUTES:${rule.minutes}"
        is TwilightRule.ByShita -> "$SHITA:${rule.shita.key}"
    }

fun decodeTwilight(value: String): TwilightRule {
    val kind = value.substringBefore(':', missingDelimiterValue = "")
    val amount = value.substringAfter(':', missingDelimiterValue = "")
    return when (kind) {
        DEGREES -> TwilightRule.DegreesBelowHorizon(amount.toDouble())
        MINUTES -> TwilightRule.MinutesAfterSunset(amount.toInt())
        SHITA -> TwilightRule.ByShita(requireNotNull(TZEIS_SHITOS.of(amount)) { "No such tzeis: $value" })
        else -> throw IllegalArgumentException("Bad twilight: $value")
    }
}

/**
 * What [read] gives, or null when it throws [IllegalArgumentException]: a value that does not parse or fit. Unlike
 * `runCatching`, any other exception, which would be a bug, still throws.
 */
inline fun <T> validOrNull(read: () -> T): T? =
    try {
        read()
    } catch (_: IllegalArgumentException) {
        null
    }

/** Dawn, for the rules that count from it; the Zmanim page shows the luach's own dawns. */
enum class Dawn(
    /** Where the sun never gets so low: these minutes before sunrise, or [DEGREES_16_1] if earlier. */
    val fallbackMinutes: Int,
    /** Its time on a day, or null where the sun stays above it. */
    internal val at: (ComprehensiveZmanimCalendar) -> Instant?,
) {
    /** The earlier dawn, or 90 minutes. */
    DEGREES_19_8(EARLY_DAWN_MINUTES, { it.alos19Point8Degrees.momentOfOccurrence }),

    /** The dawn of the [ZmanimPreset.BAAL_HATANYA], or 72 minutes. */
    DEGREES_16_9(
        DAWN_MINUTES,
        {
            ZmanimPreset.BAAL_HATANYA.shitos
                .getValue(LuachZman.DAWN)
                .time(it)
                .momentOfOccurrence
        },
    ),

    /** The luach's first dawn ([FIRST_DAWN]), or 72 minutes, as `alos72Minutes`. */
    DEGREES_16_1(DAWN_MINUTES, { FIRST_DAWN.time(it).momentOfOccurrence }),

    /** 72 seasonal minutes ([SEASONAL_DAWN]; Or LeTzion 2, 6:1). */
    SEASONAL_MINUTES_72(DAWN_MINUTES, { SEASONAL_DAWN.time(it).momentOfOccurrence }),
}

// The fallback of the earlier dawn, like 19.8° itself: no sefer read yet (ADR 0086).
private const val EARLY_DAWN_MINUTES = 90
private const val DAWN_MINUTES = 72

/**
 * Onahs run sunrise to sunset and sunset to sunrise, the night belonging to the next day (Code of Jewish Family
 * Purity, pp. 25, 63), at sea level as printed calendars give them.
 */
data class TimeRules(
    /**
     * Nightfall (tzais): the end of bein hashmashos, in minutes or degrees; by default Rabbeinu Tam's
     * [RABBEINU_TAM_MINUTES] minutes after sunset.
     */
    val nightfall: TwilightRule = TwilightRule.MinutesAfterSunset(RABBEINU_TAM_MINUTES),
    /** Minutes before sea-level sunset for candle lighting. */
    val candleLightingMinutes: Int = CANDLE_LIGHTING_DEFAULT,
    /** Set by each preset, not in the zmanim table; the luach's first dawn for a clock made without one. */
    val dawn: Dawn = Dawn.DEGREES_16_1,
    /** The end of Shabbos and Yom Tov, never before [nightfall]: set by a preset, or null to end them at nightfall. */
    val havdalah: TwilightRule? = null,
) {
    init {
        require(
            candleLightingMinutes in CANDLE_LIGHTING_MINUTES,
        ) { "Candle lighting must be in $CANDLE_LIGHTING_MINUTES minutes before sunset" }
    }

    /** The rule Shabbos and Yom Tov end by: [havdalah], or [nightfall] without one. */
    val havdalahRule: TwilightRule get() = havdalah ?: nightfall

    /** Not the library's own, which is never before plag hamincha (ADR 0105). */
    fun candleLighting(sunset: Instant): Instant = sunset - candleLightingMinutes.minutes

    companion object {
        val CANDLE_LIGHTING_MINUTES = 0..90

        internal val MINUTES_AFTER_SUNSET = 1..180

        /** A twilight's depression is less than this, and more than 0. */
        internal const val DEGREES_LIMIT = 30.0

        /** Rabbeinu Tam's minutes from sunset to nightfall (ADRs 0010, 0031); no sefer cited yet. */
        const val RABBEINU_TAM_MINUTES = 72

        /** The default minutes before sunset for candle lighting (ADRs 0010, 0042); no sefer cited. */
        private const val CANDLE_LIGHTING_DEFAULT = 18
    }
}
