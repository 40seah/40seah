package app.fortyseah.engine.time

/**
 * A time the calendar counts by: one row of the zmanim table (ADR 0042), shared so it backs up and, later, reaches
 * the other phone. The only list: the table, the settings page and the minhag's pop-ups all come from it.
 */
enum class CalendarTime(
    val key: String,
    /** Its stored form in some rules: "minutes:72", "18". */
    val stored: (TimeRules) -> String,
    /** The rules with this time read from a stored value; throws [IllegalArgumentException] when it does not fit. */
    val read: (TimeRules, String) -> TimeRules,
    /** How it is measured in some rules, for its value on screen. */
    val measure: (TimeRules) -> Measure,
) {
    NIGHTFALL(
        "zman.nightfall",
        { encodeTwilight(it.nightfall) },
        { r, v -> r.copy(nightfall = decodeTwilight(v)) },
        { it.nightfall.measure },
    ),
    CANDLE_LIGHTING(
        "zman.candle-lighting",
        { "${it.candleLightingMinutes}" },
        { r, v -> r.copy(candleLightingMinutes = v.toInt()) },
        { Measure.Minutes(it.candleLightingMinutes) },
    ),
    ;

    companion object {
        fun of(key: String): CalendarTime? = entries.firstOrNull { it.key == key }
    }
}

/**
 * The zmanim table (ADR 0042): every time's choice as stored rows, by key. Only what was set is stored; a missing
 * row, or one this version cannot read, is the starting value, so a correction to it reaches everyone who keeps it.
 */
object ZmanimTable {
    /** A luach time's row holds the keys of the shitos that are on; an empty list is off. */
    fun key(zman: LuachZman): String = "zman.${zman.key}"

    /** Null for a key that names no luach time, such as one a later version renamed. */
    fun zmanOf(key: String): LuachZman? = LuachZman.entries.firstOrNull { key(it) == key }

    /** The calendar's times from [stored] rows by key, over [base] for what the table does not hold. */
    fun timeRules(
        base: TimeRules = TimeRules(),
        stored: (String) -> String?,
    ): TimeRules =
        CalendarTime.entries.fold(base) { rules, time ->
            stored(time.key)?.let { validOrNull { time.read(rules, it) } } ?: rules
        }

    /** The rows that give [rules]; a starting value has none (null), so its row is removed. */
    fun rows(rules: TimeRules): Map<String, String?> =
        CalendarTime.entries.associate { time ->
            time.key to time.stored(rules).takeIf { it != time.stored(TimeRules()) }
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
