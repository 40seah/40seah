package app.fortyseah.zmanim

import app.fortyseah.places.Place
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** Whether this zman comes on some days only. */
val DayZman.isOccasional: Boolean
    get() =
        when (this) {
            is Zman -> this == Zman.CANDLE_LIGHTING || this == Zman.HAVDALAH
            is LuachZman -> occasional
        }

/** The zmanim at [place] by [clock] and his [shitos], as they stand at [now]. One is made for each look at the time. */
internal class ZmanTimes(
    val clock: HalachicClock,
    val place: Place,
    val now: Instant,
    private val shitos: Map<LuachZman, List<Shita>>,
) {
    private val suns = mutableMapOf<LocalDate, SunDay>()

    /** The minute the clock shows, which time left and time gone are counted from. */
    private val minute = now.roundedEarlier()

    val civilDate: LocalDate = place.dateOf(now)

    fun sun(date: LocalDate): SunDay = suns.getOrPut(date) { clock.sunDay(date, place) }

    fun isOn(zman: DayZman): Boolean = zman is Zman || shitaOf(zman) != null

    /** His shita of [zman]; null where it is off, or has one way to work it out. */
    fun shitaOf(zman: DayZman): Shita? =
        when (zman) {
            is LuachZman -> shitos[zman]?.firstOrNull()
            Zman.NIGHTFALL -> (clock.rules.nightfall as? TwilightRule.ByShita)?.shita
            else -> null
        }

    /** The shitos of [zman] to show first, his own among them. */
    fun commonOf(zman: DayZman): List<Shita> {
        val his = shitaOf(zman) ?: return emptyList()
        return ((if (zman is LuachZman) zman.common else COMMON_TZEIS) + his).distinct()
    }

    /** Every shita of [zman], for one that has a choice. */
    fun allOf(zman: DayZman): List<Shita> =
        when (zman) {
            is LuachZman -> zman.library.all
            Zman.NIGHTFALL -> TZEIS_SHITOS.all
            else -> emptyList()
        }

    /** When [zman] is on [date] by each of [by], to the minute; null where it does not come. */
    fun timesOf(
        zman: DayZman,
        date: LocalDate,
        by: List<Shita>,
    ): Map<Shita, Instant?> =
        if (zman is LuachZman) {
            val times = clock.luachBySun(sun(date), place, mapOf(zman to by)).associate { it.shita to it.at }
            by.associateWith(times::get)
        } else {
            by.associateWith { tzeisBySun(it, date, place) }
        }

    /** When [zman] is on [date] by his own shita, to the minute; null where it does not come. */
    fun timeOf(
        zman: DayZman,
        date: LocalDate,
    ): Instant? =
        when (zman) {
            is LuachZman -> timesOf(zman, date, listOfNotNull(shitaOf(zman))).values.firstOrNull()
            is Zman -> sun(date).takeIf { it.gives(zman) && comes(zman, date) }?.let { zman.on(it.times) }
        }

    private fun comes(
        zman: Zman,
        date: LocalDate,
    ): Boolean =
        when (zman) {
            Zman.CANDLE_LIGHTING -> clock.lightsCandlesBeforeSunsetOn(date, place)
            Zman.HAVDALAH -> clock.restDayEndingOn(date, place) != null
            else -> true
        }

    /** Until when [zman] of [date] can still be made by his shita, or else by a common one; null once none is left. */
    fun openUntil(
        zman: DayZman,
        date: LocalDate,
    ): Instant? {
        val his = timeOf(zman, date) ?: return null
        if (his > now || zman !is LuachZman || !zman.isDeadline) return his.takeIf { it > now }
        return timesOf(zman, date, zman.common)
            .values
            .filterNotNull()
            .filter { it > now }
            .minOrNull()
    }

    fun fact(
        zman: DayZman,
        date: LocalDate,
    ): ZmanFact {
        val at = timeOf(zman, date)
        return ZmanFact(
            zman = zman,
            date = date,
            shita = shitaOf(zman),
            at = at,
            state =
                when {
                    at == null || at > now -> ZmanState.AHEAD
                    openUntil(zman, date) != null -> ZmanState.CAUTION
                    else -> ZmanState.PASSED
                },
            away = at?.let(::away),
            isOfAnotherDay = zman != LuachZman.MIDNIGHT && at != null && place.dateOf(at) > civilDate,
            change = at?.let { timeOf(zman, date.eveningBefore())?.takeUnless { zman.isOccasional }?.laterBy(it) },
            sun = sun(date).kind,
        )
    }

    /** How long [at] is from now, before or after, by the minutes of the clock. */
    fun away(at: Instant): Duration = (at - minute).absoluteValue

    /** How much later [today] is than this, which was the day before, by the clock on the wall. */
    private fun Instant.laterBy(today: Instant): Duration = today.onTheWall() - onTheWall() - DateTimeUnit.DAY.days.days

    /** What the clock at the place shows, as a moment that a change of the clocks does not move. */
    private fun Instant.onTheWall(): Instant = toLocalDateTime(place.timeZone).toInstant(TimeZone.UTC)
}
