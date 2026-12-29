package app.fortyseah.zmanim

import app.fortyseah.places.Place
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What an alert is of. */
sealed interface AlertOf {
    /** By [shita], or by the user's own where it is null. */
    data class OfZman(
        val zman: DayZman,
        val shita: Shita? = null,
    ) : AlertOf

    /** The counting of the Omer. */
    data object OfOmer : AlertOf

    companion object {
        /** Every zman an alert can be of, in the order they are offered in. */
        val ZMANIM: List<DayZman> = TileGroup.DAY_ZMANIM + (LuachZman.entries - TileGroup.DAY_ZMANIM.toSet())
    }
}

/** An alert the user set, for every day that has what it is [of]. */
data class Alert(
    val id: String,
    val of: AlertOf,
    /** Before the zman, or for the Omer after nightfall. */
    val minutes: Int,
    val isOn: Boolean = true,
) {
    companion object {
        /** What can be chosen (the owner, 28 December 2026). */
        val MINUTES: IntProgression = 0..120 step 5

        const val FIRST_MINUTES = 20

        /** What a new one [of] this starts with: before havdalah it is still Shabbos or Yom Tov, so none would ring. */
        fun firstMinutes(of: AlertOf): Int = if (of == AlertOf.OfZman(Zman.HAVDALAH)) 0 else FIRST_MINUTES
    }
}

/** One time an [alert] rings. */
data class Ring(
    val alert: Alert,
    val at: Instant,
    /** The minute shown for the zman, or for nightfall of the Omer's night. */
    val told: Instant,
    /** When it may no longer show. */
    val until: Instant,
    /** Null where the zman has one way to work it out, as [LuachZman.only] says, and for the Omer. */
    val shita: Shita?,
    /** What is counted that night, for the Omer's alone. */
    val omer: Omer?,
    /** When Shabbos or Yom Tov before it is over, or the Omer's night begins: it never shows sooner. Null for others. */
    val notBefore: Instant? = null,
    /** Whether it rings after Shabbos, before 12 AM. */
    val isMotzeiShabbos: Boolean = false,
)

/**
 * Every ring of [alert] after [from], in order, up to [DAYS_AHEAD] days on, by this clock and the user's [shitos]. It
 * has none on Shabbos and Yom Tov, and gives them also for an alert that is off.
 */
fun HalachicClock.rings(
    alert: Alert,
    from: Instant,
    place: Place,
    shitos: Map<LuachZman, List<Shita>>,
): Sequence<Ring> {
    val last = place.dateOf(from).plusDays(DAYS_AHEAD)
    return ringsUntil(last, alert, from, place, shitos).filter { it.at > from }
}

/** The rings of the [alerts] that are on, before [until], in order: those after [from], and any due that is not over. */
fun HalachicClock.rings(
    alerts: List<Alert>,
    from: Instant,
    until: Instant,
    place: Place,
    shitos: Map<LuachZman, List<Shita>>,
): List<Ring> {
    // An alert before a zman of the next day can ring the evening before.
    val last = place.dateOf(until).dayOfNightAfter()
    return alerts
        .filter { it.isOn }
        .flatMap { ringsUntil(last, it, from, place, shitos) }
        .filter { it.until > from && it.at < until }
        .sortedBy { it.at }
}

/** The rings of [alert] for the zmanim from the evening before [from] to the date [last]. */
private fun HalachicClock.ringsUntil(
    last: LocalDate,
    alert: Alert,
    from: Instant,
    place: Place,
    shitos: Map<LuachZman, List<Shita>>,
): Sequence<Ring> {
    val own = (alert.of as? AlertOf.OfZman)?.let { of -> (of.zman as? LuachZman)?.let { it to of.shita } }
    val chosen = own?.let { (zman, shita) -> shita?.let { shitos + (zman to listOf(it)) } } ?: shitos
    val calculator = AlertCalculator(ZmanTimes(this, place, from, chosen), dawnOf(shitos))
    return (place.dateOf(from).eveningBefore()..last).asSequence().mapNotNull { calculator.ringOn(it, alert) }
}

/** Over a year: the Omer or the chametz of Erev Pesach can be 13 Hebrew months away. */
private const val DAYS_AHEAD = 400

/** How long an alert at the zman itself may show. */
private val AT_THE_TIME = 5.minutes

private class AlertCalculator(
    private val times: ZmanTimes,
    private val alos: Shita,
) {
    private val clock = times.clock
    private val place = times.place

    /** The ring for the zman of [date], or the count of the night that begins on it. */
    fun ringOn(
        date: LocalDate,
        alert: Alert,
    ): Ring? =
        when (val of = alert.of) {
            is AlertOf.OfZman -> ofZman(date, alert, of)
            AlertOf.OfOmer -> ofOmer(date, alert)
        }?.outsideOfRest()

    private fun ofZman(
        date: LocalDate,
        alert: Alert,
        of: AlertOf.OfZman,
    ): Ring? {
        val at =
            if (of.shita == null) {
                times.timeOf(of.zman, date).takeIf { times.isReached(of.zman, date) }
            } else {
                times.timesOf(of.zman, date, listOf(of.shita))[of.shita]
            }
        return at?.let {
            val until = if (alert.minutes == 0) it + AT_THE_TIME else it
            val shita = (of.shita ?: times.shitaOf(of.zman)).takeIf { of.zman.only == null }
            Ring(alert, it - alert.minutes.minutes, it, until, shita, omer = null)
        }
    }

    private fun ofOmer(
        evening: LocalDate,
        alert: Alert,
    ): Ring? {
        val counted = clock.omerCountedOn(evening, place, alos) ?: return null
        val nightfall = counted.from?.takeIf { times.isReached(Zman.NIGHTFALL, evening) } ?: return null
        val day = evening.dayOfNightAfter()
        val begins = times.timeOf(Zman.HAVDALAH, evening)?.coerceAtLeast(nightfall) ?: nightfall
        return Ring(
            alert,
            at = (nightfall + alert.minutes.minutes).coerceAtLeast(begins),
            told = nightfall,
            until = counted.until ?: return null,
            shita = null,
            omer = clock.calendarDay(day, place).omer,
            notBefore = begins,
        )
    }

    /**
     * This ring, not before havdalah and over by the minute after the next candle lighting; null on Shabbos and Yom Tov,
     * or once it is over.
     */
    private fun Ring.outsideOfRest(): Ring? {
        val date = place.dateOf(at)
        val (over, coming) =
            clock
                .restWindows(date.eveningBefore(), date.dayOfNightAfter(), place)
                .partition { shown(it).endExclusive <= at }
        val last = coming.firstOrNull()?.let { shown(it).start }
        return copy(
            until = listOfNotNull(until, last).min(),
            notBefore = listOfNotNull(notBefore, over.lastOrNull()?.let { shown(it).endExclusive }).maxOrNull(),
            isMotzeiShabbos = date.dayOfWeek == DayOfWeek.SATURDAY && over.any { it.last == date },
        ).takeIf { at < it.until }
    }

    /**
     * When [window] begins and ends by the times the app shows, which in the far north are not the window's: once the
     * minute of candle lighting is over, or where the sun never rises and there is none, by nightfall at the latest.
     */
    private fun shown(window: RestWindow): OpenEndRange<Instant> {
        val told = window.span.rounded()
        val begins =
            times.timeOf(Zman.CANDLE_LIGHTING, window.eve)?.plus(1.minutes)
                ?: listOfNotNull(told.start, times.timeOf(Zman.NIGHTFALL, window.eve)).min()
        val over = times.timeOf(Zman.HAVDALAH, window.last) ?: told.endExclusive
        return begins..<over
    }
}
