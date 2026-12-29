package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.BeinonisDays
import app.fortyseah.engine.rules.Day31Alone
import app.fortyseah.engine.rules.FixedRules
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.dayNumberOn
import app.fortyseah.zmanim.monthLength

/** Counts the days of onah beinonis after a sighting, and says which of them is its second day (ADR 0078). */
internal class BeinonisCount(
    private val ves: VestosRules,
    private val fixed: FixedRules,
    private val clock: HalachicClock,
    private val months: MonthDates,
) {
    /** The days of onah beinonis after sighting [sightingId] in [o], each counted from it, day 1 included. */
    fun days(
        sightingId: String,
        o: OnahSlot,
    ): List<Reason.OnahBeinonis> {
        fun day(n: Int) = Reason.OnahBeinonis(sightingId, o, n, byDate = false)
        // A month that lacks the date keeps both days around it (yom hachodesh's missing-day setting is its own).
        val date =
            (months.dateNextMonth(o.dayDate)?.let(::listOf) ?: months.aroundMissingDate(o.dayDate))
                .map { Reason.OnahBeinonis(sightingId, o, o.dayDate.dayNumberOn(it), byDate = true) }
        val first = day(fixed.beinonisDay)
        val second = day(fixed.beinonisSecondDay)
        return when (ves.onahBeinonisDays) {
            BeinonisDays.DAYS_30_AND_31 -> {
                listOf(first, second)
            }

            BeinonisDays.DAY_30 -> {
                listOf(first)
            }

            BeinonisDays.DAY_31 -> {
                listOf(second)
            }

            BeinonisDays.DAY_31_AND_30_AFTER_SHORT_MONTH -> {
                listOfNotNull(first.takeIf { clock.hebrewDate(o.dayDate).monthLength == SHORT_MONTH }, second)
            }

            BeinonisDays.DATE_ONLY -> {
                date
            }

            BeinonisDays.DAY_30_AND_DATE -> {
                listOf(first) + date.filter { it.day != first.day }
            }
        }
    }

    /** Day 30 of onah beinonis, its first day by count. */
    fun isDay30(reason: Reason.OnahBeinonis): Boolean = !reason.byDate && reason.day == fixed.beinonisDay

    /** Day 31 of onah beinonis by count, not by date. */
    fun isDay31(reason: Reason.OnahBeinonis): Boolean = !reason.byDate && reason.day == fixed.beinonisSecondDay

    /**
     * The second day of onah beinonis by count, which needs less than its first day or the date: on mikvah night (BB
     * 18:6) and for its bedikah by the setting (BB 11:1). Day 31 alone is one only by the setting.
     */
    fun isSecondDay(reason: Reason.OnahBeinonis): Boolean {
        val beside30 = days(reason.sightingId, reason.from).any(::isDay30)
        return isDay31(reason) && (beside30 || ves.day31Alone == Day31Alone.LIKE_A_SECOND_DAY)
    }

    private companion object {
        /** A Hebrew month of 29 days. */
        const val SHORT_MONTH = 29
    }
}
