package app.fortyseah.ui.model

import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.Onah
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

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

    /**
     * The time saved for a period that began on [PastPeriod.date] by day or at night. A day sighting is saved at
     * midday; a night sighting on the evening of that date, half an hour after nightfall, well inside the night.
     */
    fun instant(
        period: PastPeriod,
        day: DayBoundaries,
    ): Instant =
        when (period.onah) {
            Onah.DAY -> day.sunrise + (day.sunset - day.sunrise) / 2
            Onah.NIGHT -> day.nightfall + 30.minutes
        }
}
