package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.BedikahDate
import app.fortyseah.engine.rules.BedikahFrom
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.MissedBedikahDay
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SeparationRules
import app.fortyseah.engine.rules.bedikahDates
import app.fortyseah.engine.rules.countNeedsBedikah
import app.fortyseah.engine.rules.countedDays
import app.fortyseah.engine.rules.missedBedikahDates
import app.fortyseah.engine.rules.uncountedDays
import app.fortyseah.zmanim.HalachicClock
import kotlinx.datetime.LocalDate

/** The bedikos of the seven days: the day each counts for, the days that count as missed, and one before sunrise. */
internal class SevenDayBedikos(
    private val clock: HalachicClock,
    private val sep: SeparationRules,
    private val entries: List<Entry>,
    /** The onah of the latest entry she made, estimates left out. */
    entered: OnahSlot?,
    private val flags: MutableSet<Flag>,
) {
    /** Each bedikah entry's day, by [SeparationRules.bedikahFrom]. */
    val dates: Map<String, BedikahDate> = clock.bedikahDates(entries, sep.bedikahFrom)

    /**
     * Days already over (an entry was made on a later Hebrew day) whose recorded bedikos all count for no day, too
     * early or late, where [SeparationRules.missedBedikahDay] asks her: missed too, the stricter side. Only day 1 and the last move it.
     */
    val overUncounted: Set<LocalDate> =
        if (sep.missedBedikahDay.asksHer) {
            val over = entered?.dayDate
            dates.values.uncountedDays.filterTo(mutableSetOf()) { over != null && it < over }
        } else {
            emptySet()
        }

    /** Days of the seven days she said she did not check on, with [overUncounted], where the setting asks her. */
    val missedDays: Set<LocalDate> =
        if (sep.missedBedikahDay.asksHer) clock.missedBedikahDates(entries) + overUncounted else emptySet()

    /** Whether a missed [last] day of seven from [first] only adds a day, by the setting; if not, they start again. */
    fun addsADay(
        first: LocalDate,
        last: LocalDate,
    ): Boolean =
        when (sep.missedBedikahDay) {
            MissedBedikahDay.ADD_A_DAY -> true
            MissedBedikahDay.ADD_A_DAY_IF_CHECKED_BETWEEN -> dates.values.countedDays.any { it > first && it < last }
            MissedBedikahDay.RECOUNT, MissedBedikahDay.ASK_RAV -> false
        }

    /** A bedikah of the seven days after dawn but before sunrise, which counts for no day by the setting. */
    fun flagBeforeSunrise(cycles: List<Cycle>) {
        if (sep.bedikahFrom != BedikahFrom.SUNRISE) return
        val fromDawn = clock.bedikahDates(entries, BedikahFrom.DAWN)
        // Only where the day has no bedikah that counts, and the count needs one: then the question changes it.
        val counted = dates.values.countedDays
        for (e in entries) {
            val fromSunrise = dates[e.id] ?: continue
            // Not for a count a sighting cancelled. It is recorded, so raised whatever she ticks.
            val needed = cycles.any { !it.endedBySighting && it.countNeedsBedikah(fromSunrise.date) }
            if (!needed || fromSunrise.date in counted || fromSunrise.tooEarly == null) continue
            if (fromDawn.getValue(e.id).tooEarly == null) {
                flags += Flag.ask(RavQuestion.BEDIKAH_BEFORE_SUNRISE, e.at, e.id)
            }
        }
    }
}
