package app.fortyseah.engine.rules

import app.fortyseah.zmanim.Onah
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The timeline's own answers to "when is she separated". The periods and onahs here are made up. */
class TimelineFactsTest {
    private val mikvah = Instant.parse("2027-01-10T23:00:00Z")
    private val periods =
        listOf(
            Period(PeriodKind.SEVEN_DAYS, mikvah - 200.hours, mikvah, Reason.NoEntries),
            Period(PeriodKind.PERMITTED, mikvah, null, Reason.NoEntries),
        )

    private val night = OnahSlot(LocalDate(2027, 1, 11), Onah.NIGHT)

    private fun onah(
        start: Instant,
        end: Instant,
        bedikah: BedikahOnOnah? = BedikahOnOnah.REQUIRED,
        awaitedUntil: Instant? = null,
    ) = VesesOnah(
        night,
        HebrewLocalDate(5787, HebrewMonth.SHEVAT, 3),
        start,
        end,
        emptyList(),
        isApproximate = false,
        beginsBy = null,
        endsBy = null,
        beginsIn = night,
        bedikah = bedikah,
        bedikahAwaitedUntil = awaitedUntil,
    )

    private fun timeline(vararg onahs: VesesOnah) = Timeline(periods, onahs.toList(), emptyList(), emptyList(), null)

    @Test
    fun anOnahWaitsForItsBedikahOnlyWithinOnePermittedPeriod() {
        // Begun and ended while permitted: she is held until its bedikah.
        val after = onah(mikvah + 10.hours, mikvah + 20.hours)
        assertEquals(listOf(after), timeline(after).onahsAwaitingBedikah)
        val held = timeline(after).separatedSpans.single { it.by == SeparatedBy.ONAH }
        assertEquals(null, held.end)
        // Begun before the mikvah, ended after it: no bedikah is asked for, and it ends with its onah.
        val spanning = onah(mikvah - 2.hours, mikvah + 8.hours)
        assertEquals(emptyList(), timeline(spanning).onahsAwaitingBedikah)
        assertEquals(spanning.end, timeline(spanning).separatedSpans.single { it.by == SeparatedBy.ONAH }.end)
    }

    @Test
    fun aReminderBedikahIsAwaitedUntilItsTimeARequiredOneUntilRecorded() {
        val end = mikvah + 20.hours
        val reminder = onah(mikvah, end, BedikahOnOnah.REMINDER_ONLY, awaitedUntil = end + 1.days)
        assertTrue(reminder.awaitsBedikah(end))
        assertFalse(reminder.awaitsBedikah(end + 1.days))
        assertTrue(onah(mikvah, end, BedikahOnOnah.REQUIRED).awaitsBedikah(end + 10.days))
    }
}
