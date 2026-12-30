package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.BedikahDate
import app.fortyseah.engine.rules.BedikahFrom
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SeparationRules
import app.fortyseah.engine.rules.bedikahDate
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
    /** The latest entry she made, estimates left out. */
    private val latest: Entry?,
    private val flags: MutableSet<Flag>,
) {
    /** Each day taken as day 1 so far ([startOn]). */
    val firstDays: Set<LocalDate>
        field = mutableSetOf()

    /** Each bedikah entry's day, by [SeparationRules]. */
    var dates: Map<String, BedikahDate> = clock.bedikahDates(entries, sep, firstDays)
        private set

    private var countedDays: Set<LocalDate> = dates.values.countedDays

    /**
     * Days already over (an entry was made once none could count for them) whose recorded bedikos all count for no day,
     * too early or late, where [SeparationRules.missedBedikahDay] asks her: missed too, but no night that stays moves.
     */
    var overUncounted: Set<LocalDate> = uncountedAndOver()
        private set

    private val answeredMissed: Set<LocalDate> =
        if (sep.missedBedikahDay.asksHer) clock.missedBedikahDates(entries) else emptySet()

    private fun uncountedAndOver(): Set<LocalDate> {
        if (latest == null || !sep.missedBedikahDay.asksHer) return emptySet()
        val then = clock.bedikahDate(latest.at, latest.place, sep, firstDays)
        // Her mikvah is at night, so the days before it are over, though one more bedikah might have counted.
        val mikvahNight = clock.classify(latest.at, latest.place).dayDate.takeIf { latest.type == EntryType.MIKVAH }
        return dates.values.uncountedDays.filterTo(mutableSetOf()) {
            then.isPast(it) || (mikvahNight != null && it < mikvahNight)
        }
    }

    /** Whether she said she did not check on [date], where the setting asks her, and made none that counts since. */
    fun saidMissed(date: LocalDate): Boolean = date in answeredMissed && date !in countedDays

    /** Whether [date] counts as missed: [saidMissed] or [overUncounted]. */
    fun isMissed(date: LocalDate): Boolean = date in overUncounted || saidMissed(date)

    /** Takes [date] as day 1, whose bedikah can end sooner ([app.fortyseah.engine.rules.bedikahEnd]). */
    fun startOn(date: LocalDate) {
        if (!firstDays.add(date) || sep.bedikahAfterSunset.run { dayOneMinutes == seasonalMinutes }) return
        dates += clock.bedikahDates(entries.filter { dates[it.id]?.date == date }, sep, firstDays)
        countedDays = dates.values.countedDays
        overUncounted = uncountedAndOver()
    }

    /** A bedikah of the seven days after dawn but before sunrise, which counts for no day by the setting. */
    fun flagBeforeSunrise(cycles: List<Cycle>) {
        if (sep.bedikahFrom != BedikahFrom.SUNRISE) return
        val fromDawn = clock.bedikahDates(entries, sep.copy(bedikahFrom = BedikahFrom.DAWN), firstDays)
        // Only where the day has no bedikah that counts, and the count needs one: then the question changes it.
        for (e in entries) {
            val fromSunrise = dates[e.id] ?: continue
            // Not for a count a sighting cancelled. It is recorded, so raised whatever she ticks.
            val needed = cycles.any { !it.endedBySighting && it.countNeedsBedikah(fromSunrise.date) }
            if (!needed || fromSunrise.date in countedDays || fromSunrise.tooEarly == null) continue
            if (fromDawn.getValue(e.id).tooEarly == null) {
                flags += Flag.ask(RavQuestion.BEDIKAH_BEFORE_SUNRISE, e.at, e.id)
            }
        }
    }
}
