package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar

/** What the zmanim app's home screen widgets show at one moment: [HalachicClock.atAGlance]'s answer. */
data class AtAGlance(
    val today: Today,
    /** The last to pass of the zmanim that the banner's next one is of; one still open by a later shita has not. */
    val passed: ZmanFact?,
    /** The next of them after the zman that the leading card tells; the banner's next where that card tells none. */
    val after: ZmanFact?,
    /** The zmanim of the user's tiles in the order of the day; one with no time last. */
    val zmanim: List<ZmanFact>,
    /** The one of [zmanim] that is over first; null once all are. */
    val next: ZmanFact?,
    val rest: ComingRest,
)

/** The Shabbos or Yom Tov that is on, or that comes first; days in a row are one. */
data class ComingRest(
    val days: List<CalendarDay>,
    /**
     * The candles lit before sunset, of the first day whose sunset, or what stands in its place, is not over; else the
     * last. Such are the first of [days]' own and a Friday of Yom Tov's, and none that are lit after nightfall.
     */
    val candles: ZmanFact,
    val ends: RestEnd,
    /** Null where none of [days] is a Shabbos with one. */
    val parsha: JewishCalendar.Parsha?,
)
