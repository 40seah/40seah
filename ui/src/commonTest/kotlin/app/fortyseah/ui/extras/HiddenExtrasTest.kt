package app.fortyseah.ui.extras

import app.fortyseah.testing.History
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.model.todayView
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The hidden countdown, and when the celebration may run. The history here is synthetic. */
class HiddenExtrasTest {
    @Test
    fun itRunsOnlyWhilePermitted() {
        assertTrue(celebrationAllowed(History().todayView("2026-11-29T10:00")), "no entries")
        assertFalse(celebrationAllowed(sampleSighting().todayView("2026-12-01T10:00")), "niddah")
        assertFalse(celebrationAllowed(sampleSeparation().todayView("2026-12-06T10:00")), "seven days")
        assertTrue(celebrationAllowed(sampleCycle().todayView("2026-12-14T10:00")), "after mikvah")
        assertFalse(celebrationAllowed(sampleCycle().todayView("2026-12-28T12:00")), "onah beinonis")
        val shailah = sampleCycle().apply { shailah("2026-12-14T09:00") }
        assertFalse(celebrationAllowed(shailah.todayView("2026-12-14T10:00")), "open shailah")
        assertFalse(celebrationAllowed(null), "no place yet")
    }

    @Test
    fun tapsCountDownFromWhereTheHoldArmedIt() {
        val countdown = SecretCountdown(start = 3)
        assertFalse(countdown.tap(), "a tap before the hold does nothing")
        assertNull(countdown.left)
        countdown.arm()
        assertEquals(3, countdown.left)
        assertFalse(countdown.tap())
        assertFalse(countdown.tap())
        assertEquals(1, countdown.left)
        assertTrue(countdown.tap(), "the last tap fires")
        assertNull(countdown.left, "and disarms")
        assertFalse(countdown.tap())
    }

    @Test
    fun aResetDisarms() {
        val countdown = SecretCountdown()
        countdown.arm()
        countdown.tap()
        countdown.reset()
        assertNull(countdown.left)
        assertFalse(countdown.tap())
    }
}
