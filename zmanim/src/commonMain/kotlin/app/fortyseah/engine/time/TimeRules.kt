package app.fortyseah.engine.time

/** How a time after sunset is found: a depression of the sun below the horizon, or fixed minutes after sunset. */
sealed interface TwilightRule {
    /** When the sun's center is [degrees] below the geometric horizon, as KosherJava measures it. */
    data class DegreesBelowHorizon(
        val degrees: Double,
    ) : TwilightRule {
        init {
            require(degrees > 0.0 && degrees < 30.0) { "Degrees below the horizon must be between 0 and 30" }
        }
    }

    /** A fixed number of clock minutes after sunset. */
    data class MinutesAfterSunset(
        val minutes: Int,
    ) : TwilightRule {
        init {
            require(minutes in 1..180) { "Minutes after sunset must be between 1 and 180" }
        }
    }
}

/** The stored form of a twilight: "minutes:72" or "degrees:8.5". */
fun encodeTwilight(rule: TwilightRule): String =
    when (rule) {
        is TwilightRule.DegreesBelowHorizon -> "degrees:${rule.degrees}"
        is TwilightRule.MinutesAfterSunset -> "minutes:${rule.minutes}"
    }

fun decodeTwilight(value: String): TwilightRule {
    val (kind, amount) = value.split(':', limit = 2).also { require(it.size == 2) { "Bad twilight: $value" } }
    return when (kind) {
        "degrees" -> TwilightRule.DegreesBelowHorizon(amount.toDouble())
        "minutes" -> TwilightRule.MinutesAfterSunset(amount.toInt())
        else -> throw IllegalArgumentException("Bad twilight: $value")
    }
}

/**
 * Onahs run sunrise to sunset and sunset to sunrise, the night belonging to the next day (Code of Jewish Family
 * Purity, pp. 25, 63), at sea level as printed calendars give them.
 */
data class TimeRules(
    /**
     * Nightfall (tzais): end of bein hashmashos, the earliest time for mikvah night, and the end of Shabbos and Yom
     * Tov. Rabbeinu Tam's 72 minutes by default; Custom takes minutes or degrees.
     */
    val nightfall: TwilightRule = TwilightRule.MinutesAfterSunset(72),
    /** Minutes before sea-level sunset for candle lighting. */
    val candleLightingMinutes: Int = 18,
) {
    init {
        require(
            candleLightingMinutes in CANDLE_LIGHTING_MINUTES,
        ) { "Candle lighting must be 0 to 90 minutes before sunset" }
    }

    companion object {
        val CANDLE_LIGHTING_MINUTES = 0..90
    }
}
