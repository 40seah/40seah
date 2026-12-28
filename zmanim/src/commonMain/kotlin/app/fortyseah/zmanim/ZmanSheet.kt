package app.fortyseah.zmanim

import app.fortyseah.places.Place
import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** A zman of a day by one shita, for its sheet. */
data class ShitaTime(
    val shita: Shita,
    /** To the minute, for Kiddush Levana also on another date; null where the sun gives none. */
    val at: Instant?,
    val hasPassed: Boolean,
    /** Until it, or since it, by the minutes of the clock; null when that is a day or more. */
    val away: Duration?,
)

/** The shitos of one zman on one day, built around the user's own. Each list is in the order of the clock. */
data class ZmanSheet(
    val mine: ZmanFact,
    /** The common ones before [mine]. */
    val earlier: List<ShitaTime>,
    /** The common ones after [mine] that have passed too. */
    val passed: List<ShitaTime>,
    /** The common ones after [mine], still to come. */
    val later: List<ShitaTime>,
    /** Every other one the library has. */
    val others: List<ShitaTime>,
) {
    /** The first of [later] can still be made: a last time, over by the user's shita. */
    val canStillMakeIt: Boolean get() = mine.state == ZmanState.CAUTION
}

/** The sheet of [zman] on [date] at [place], as it stands at [now], by this clock and the user's [shitos]. */
fun HalachicClock.zmanSheet(
    zman: DayZman,
    date: LocalDate,
    place: Place,
    now: Instant,
    shitos: Map<LuachZman, List<Shita>>,
): ZmanSheet {
    val times = ZmanTimes(this, place, now, shitos)
    val mine = times.fact(zman, date)

    fun Duration.near() = takeIf { it < 1.days }

    fun listed(by: List<Shita>) =
        times
            .timesOf(zman, date, by - listOfNotNull(mine.shita))
            .map { (shita, at) -> ShitaTime(shita, at, at != null && at <= now, at?.let { times.away(it).near() }) }
            .sortedWith(compareBy(nullsLast()) { it.at })
    val common = times.commonOf(zman)
    val (earlier, after) = listed(common).partition { it.at != null && mine.at != null && it.at < mine.at }
    val (passed, later) = after.partition { it.hasPassed }
    return ZmanSheet(
        mine.copy(away = mine.away?.near()),
        earlier,
        passed,
        later,
        listed(times.allOf(zman) - common.toSet()),
    )
}
