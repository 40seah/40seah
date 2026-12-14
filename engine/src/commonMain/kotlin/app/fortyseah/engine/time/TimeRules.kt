package app.fortyseah.engine.time

/**
 * How a time after sunset is found: a depression of the sun below the horizon, or fixed minutes after sunset.
 */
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

/** Whether Yom Tov is kept for one day (Israel) or two. */
enum class YomTovDays {
    /** Israel when the place's time zone is Israel's, two days anywhere else. */
    BY_PLACE,
    ONE_DAY_ISRAEL,
    TWO_DAYS_DIASPORA,
}

/**
 * The time-related rules of a preset: the local times. The onahs themselves run from sunrise to sunset and from
 * sunset to sunrise, with the night belonging to the next day (Code of Jewish Family Purity, pp. 25 and 63), at
 * sea level as printed calendars give them.
 */
data class TimeRules(
    /**
     * Nightfall (tzais): end of bein hashmashos and the earliest time for mikvah night. Rabbeinu Tam's 72
     * minutes by default, like every other nightfall-based time; Custom takes minutes or degrees.
     */
    val nightfall: TwilightRule = TwilightRule.MinutesAfterSunset(72),
    /** End of Shabbos and Yom Tov. Never earlier than nightfall, so nothing is scheduled too early. */
    val havdalah: TwilightRule = TwilightRule.MinutesAfterSunset(72),
    /** Minutes before sea-level sunset for candle lighting. */
    val candleLightingMinutes: Int = 18,
    val yomTovDays: YomTovDays = YomTovDays.BY_PLACE,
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
