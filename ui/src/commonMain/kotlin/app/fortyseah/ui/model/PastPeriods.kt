package app.fortyseah.ui.model

import app.fortyseah.engine.time.Onah
import kotlinx.datetime.LocalDate

/** One past period for the Past periods card: the date it began and whether by day or at night. */
data class PastPeriod(
    val date: LocalDate,
    val onah: Onah,
)

/** The Past periods card: up to [MAX] start dates, newest first. */
object PastPeriods {
    const val MAX = 6

    /** [list] with [period] added, newest first, without a second period on the same date. */
    fun add(
        list: List<PastPeriod>,
        period: PastPeriod,
    ): List<PastPeriod> = (list.filter { it.date != period.date } + period).sortedByDescending { it.date }.take(MAX)
}
