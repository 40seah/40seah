package app.fortyseah.engine.time

/**
 * The zmanim table (ADR 0040): every time's choice as stored rows, by key. Only what was set is stored; a missing
 * row, or one this version cannot read, is the starting value, so a correction to it reaches everyone who keeps it.
 */
object ZmanimTable {
    const val NIGHTFALL = "zman.nightfall"
    const val CANDLE_LIGHTING = "zman.candle-lighting"

    /** The rows of the times the calendar counts by, which travel with it: to the backup, later to the other phone. */
    val calendarKeys: Set<String> = setOf(NIGHTFALL, CANDLE_LIGHTING)

    /** The row of a luach time; it holds the keys of the shitos that are on, and an empty list is off. */
    fun key(zman: LuachZman): String = "zman.${zman.key}"

    /** The luach time whose row is [key]. */
    fun zmanOf(key: String): LuachZman = LuachZman.entries.first { key(it) == key }

    /** The calendar's two times, from [stored] rows by key. */
    fun timeRules(stored: (String) -> String?): TimeRules {
        val start = TimeRules()
        return TimeRules(
            nightfall = stored(NIGHTFALL)?.let { validOrNull { decodeTwilight(it) } } ?: start.nightfall,
            candleLightingMinutes =
                stored(CANDLE_LIGHTING)?.toIntOrNull()?.takeIf { it in TimeRules.CANDLE_LIGHTING_MINUTES }
                    ?: start.candleLightingMinutes,
        )
    }

    /** The rows that give [rules]; a starting value has none (null), so its row is removed. */
    fun rows(rules: TimeRules): Map<String, String?> {
        val start = TimeRules()
        return mapOf(
            NIGHTFALL to encodeTwilight(rules.nightfall).takeIf { rules.nightfall != start.nightfall },
            CANDLE_LIGHTING to
                "${rules.candleLightingMinutes}".takeIf { rules.candleLightingMinutes != start.candleLightingMinutes },
        )
    }

    /** The shitos on for [zman], from its row's shita keys: no row is the starting list, an unknown key is skipped. */
    fun shitos(
        zman: LuachZman,
        stored: List<String>?,
    ): List<Shita> = stored?.let { keys -> zman.shitos.filter { it.key in keys } } ?: zman.starting

    /** The row for [shitos] of [zman]; null when they are the starting list, so the row is removed. */
    fun row(
        zman: LuachZman,
        shitos: List<Shita>,
    ): List<String>? = shitos.map { it.key }.takeIf { shitos != zman.starting }
}
