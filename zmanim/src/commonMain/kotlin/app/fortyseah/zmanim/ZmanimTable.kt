package app.fortyseah.zmanim

/**
 * A time the calendar counts by that can be set: one row of the zmanim table, shared so it backs up and,
 * later, reaches the other phone. The only list: the table, the settings page and the minhag's pop-ups all come from it.
 */
enum class CalendarTime(
    val zman: Zman,
    val key: String,
    /** Its stored form in some rules: "minutes:72", "18". */
    val stored: (TimeRules) -> String,
    /** The rules with this time read from a stored value; throws [IllegalArgumentException] when it does not fit. */
    val read: (TimeRules, String) -> TimeRules,
    /** How it is measured in some rules, for its value on screen. */
    val measure: (TimeRules) -> Measure,
) {
    NIGHTFALL(
        Zman.NIGHTFALL,
        "zman.nightfall",
        { encodeTwilight(it.nightfall) },
        { r, v -> r.copy(nightfall = decodeTwilight(v)) },
        { it.nightfall.measure },
    ),
    CANDLE_LIGHTING(
        Zman.CANDLE_LIGHTING,
        "zman.candle-lighting",
        { "${it.candleLightingMinutes}" },
        { r, v -> r.copy(candleLightingMinutes = v.toInt()) },
        { Measure.Minutes(it.candleLightingMinutes.toDouble()) },
    ),
    ;

    companion object {
        fun of(key: String): CalendarTime? = entries.firstOrNull { it.key == key }

        /** The row that sets [zman]; null for one with no setting of its own. */
        fun of(zman: Zman): CalendarTime? = entries.firstOrNull { it.zman == zman }
    }
}

/**
 * The zmanim table: every time's choice as stored rows, by key. Only what was set is stored: with no row
 * this version can read, a calendar's time is her minhag's and a luach time has the app's starting list.
 */
object ZmanimTable {
    /** A luach time's row holds the keys of the shitos that are on; an empty list is off. */
    fun key(zman: LuachZman): String = "zman.${zman.key}"

    /** The luach time whose row has this [key]; a key of no luach time throws. */
    fun zmanOf(key: String): LuachZman = LuachZman.entries.first { key(it) == key }

    /** The zman whose row has this [key], a calendar's time or a luach's; any other key throws. */
    fun dayZmanOf(key: String): DayZman = CalendarTime.of(key)?.zman ?: zmanOf(key)

    /** The calendar's times from [stored] rows by key, over [base] for what the table does not hold. */
    fun timeRules(
        base: TimeRules,
        stored: (String) -> String?,
    ): TimeRules =
        CalendarTime.entries.fold(base) { rules, time ->
            stored(time.key)?.let { validOrNull { time.read(rules, it) } } ?: rules
        }

    /** The calendar's times that [rules] and [other] have differently. */
    fun unlike(
        rules: TimeRules,
        other: TimeRules,
    ): List<CalendarTime> = CalendarTime.entries.filter { it.stored(rules) != it.stored(other) }

    /** The rows that give [rules] over [base]; a time of the base has none (null), so its row is removed. */
    fun rows(
        rules: TimeRules,
        base: TimeRules,
    ): Map<String, String?> {
        val hers = unlike(rules, base)
        return CalendarTime.entries.associate { time -> time.key to time.stored(rules).takeIf { time in hers } }
    }

    /** The shitos of [zman] that its row's [stored] keys turn on, in the library's order; an unknown key is skipped. */
    fun shitos(
        zman: LuachZman,
        stored: List<String>,
    ): List<Shita> = zman.library.all.filter { it.key in stored }
}
