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

/** Where any zman of a civil date stands at [now] in [place], by this clock and the user's [shitos]. */
fun HalachicClock.zmanFacts(
    place: Place,
    now: Instant,
    shitos: Map<LuachZman, List<Shita>>,
): (DayZman, LocalDate) -> ZmanFact = ZmanTimes(this, place, now, shitos)::fact

/** The zmanim at [place] by [clock] and the user's [shitos], as they stand at [now]. One is made for each look at the time. */
internal class ZmanTimes(
    val clock: HalachicClock,
    val place: Place,
    val now: Instant,
    private val shitos: Map<LuachZman, List<Shita>>,
) {
    private val suns = mutableMapOf<LocalDate, SunDay>()

    /** The minute the clock shows, which time left and time gone are counted from. */
    private val minute = now.roundedEarlier()

    private val civilDate: LocalDate = place.dateOf(now)

    fun sun(date: LocalDate): SunDay = suns.getOrPut(date) { clock.sunDay(date, place) }

    fun isOn(zman: DayZman): Boolean = zman is Zman || shitaOf(zman) != null

    /** The user's shita of [zman]; null where it is off, or has one way to work it out. */
    fun shitaOf(zman: DayZman): Shita? =
        when (zman) {
            is LuachZman -> shitos[zman]?.firstOrNull()
            Zman.NIGHTFALL -> (clock.rules.nightfall as? TwilightRule.ByShita)?.shita
            else -> null
        }

    /** The shitos of [zman] to show first, the user's own among them. */
    fun commonOf(zman: DayZman): List<Shita> {
        val own = shitaOf(zman) ?: return emptyList()
        return ((if (zman is LuachZman) zman.common else COMMON_TZEIS) + own).distinct()
    }

    /** Every shita of [zman], for one that has a choice. */
    fun allOf(zman: DayZman): List<Shita> =
        when (zman) {
            is LuachZman -> zman.library.all
            Zman.NIGHTFALL -> TZEIS_SHITOS.all
            else -> emptyList()
        }

    /**
     * When [zman] is on [date] by each of [by], to the minute; null where it does not come. Kiddush Levana's are of the
     * month whose time by the user's own shita is on [date], and by another can be on another date.
     */
    fun timesOf(
        zman: DayZman,
        date: LocalDate,
        by: List<Shita>,
    ): Map<Shita, Instant?> {
        if (zman !is LuachZman) return by.associateWith { tzeisBySun(it, date, place) }
        if (by.any { it.isOfTheMoon }) {
            val month = shitaOf(zman)?.let { clock.monthOfKiddushLevana(zman, it, date, place) }
            return by.associateWith { shita -> month?.let { clock.kiddushLevanaAt(zman, shita, it, place) } }
        }
        val times = clock.luachBySun(sun(date), place, mapOf(zman to by)).associate { it.shita to it.at }
        return by.associateWith(times::get)
    }

    /** When [zman] is on [date] by the user's own shita, to the minute; null where it does not come. */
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

    /** The common shita that closes first of those by which [zman] of [date] is still open; null where none is. */
    private fun openBy(
        zman: DayZman,
        date: LocalDate,
    ): OpenShita? =
        timesOf(zman, date, (zman as? LuachZman)?.takeIf { it.isDeadline }?.common.orEmpty())
            .mapNotNull { (shita, at) -> at?.takeIf { it > now }?.let { OpenShita(shita, it) } }
            .minByOrNull { it.until }

    fun fact(
        zman: DayZman,
        date: LocalDate,
    ): ZmanFact {
        val at = timeOf(zman, date)
        val openBy = if (at == null || at > now) null else openBy(zman, date)
        return ZmanFact(
            zman = zman,
            date = date,
            shita = shitaOf(zman),
            at = at,
            isReached = zman !is Zman || sun(date).reaches(zman),
            state =
                when {
                    at == null || at > now -> ZmanState.AHEAD
                    openBy != null -> ZmanState.CAUTION
                    else -> ZmanState.PASSED
                },
            openBy = openBy,
            away = at?.let(::away),
            isOfAnotherDay = zman != LuachZman.MIDNIGHT && at != null && isOfAnotherDay(at),
            change = at?.let { timeOf(zman, date.eveningBefore())?.takeUnless { zman.isOccasional }?.laterBy(it) },
            sun = sun(date).kind,
        )
    }

    /** Whether [at] is on a coming civil day. */
    fun isOfAnotherDay(at: Instant): Boolean = place.dateOf(at) > civilDate

    /** How long [at] is from now, before or after, by the minutes of the clock. */
    fun away(at: Instant): Duration = (at - minute).absoluteValue

    /** How much later [today] is than this, which was the day before, by the clock on the wall. */
    private fun Instant.laterBy(today: Instant): Duration = today.onTheWall() - onTheWall() - DateTimeUnit.DAY.days.days

    /** What the clock at the place shows, as a moment that a change of the clocks does not move. */
    private fun Instant.onTheWall(): Instant = toLocalDateTime(place.timeZone).toInstant(TimeZone.UTC)
}
