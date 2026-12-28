package app.fortyseah.zmanim

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange

/** The days of [count] Hebrew months, one after another from the winter of 5786. */
internal fun hebrewMonths(count: Int): Sequence<LocalDateRange> =
    generateSequence(hebrewMonthDays(LocalDate(2026, 1, 1))) { hebrewMonthDays(it.endInclusive.dayOfNightAfter()) }
        .take(count)

/** Each of [zmanim] by its shita of this [key]. */
internal fun shitosBy(
    key: String,
    vararg zmanim: LuachZman,
): Map<LuachZman, List<Shita>> = zmanim.associateWith { listOf(checkNotNull(it.library.of(key)) { "$it $key" }) }
