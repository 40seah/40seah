package app.fortyseah.ui.extras

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Presets
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.ui.model.todayView
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The hidden countdown, and when the celebration may run. The history here is synthetic. */
class HiddenExtrasTest {
    private fun entry(
        type: EntryType,
        at: String,
    ) = Instant.parse(at).let { Entry(id = "$type-$at", type = type, at = it, place = brooklyn) }

    private val sighting = entry(EntryType.SIGHTING, "2026-11-29T15:00:00Z")
    private val hefsek = entry(EntryType.HEFSEK, "2026-12-03T20:00:00Z")
    private val mikvah = entry(EntryType.MIKVAH, "2026-12-11T01:00:00Z")

    private fun allowedAt(
        now: String,
        vararg entries: Entry,
    ): Boolean {
        val at = Instant.parse(now)
        return celebrationAllowed(
            todayView(Engine.status(entries.toList(), Presets.standardAshkenazi, brooklyn, at), brooklyn, at),
        )
    }

    @Test
    fun itRunsOnlyWhilePermitted() {
        assertTrue(allowedAt("2026-11-29T15:00:00Z"), "no entries")
        assertFalse(allowedAt("2026-12-01T15:00:00Z", sighting), "niddah")
        assertFalse(allowedAt("2026-12-06T15:00:00Z", sighting, hefsek), "seven days")
        assertTrue(allowedAt("2026-12-14T15:00:00Z", sighting, hefsek, mikvah), "after mikvah")
        assertFalse(allowedAt("2026-12-28T17:00:00Z", sighting, hefsek, mikvah), "onah beinonis")
        val shailah = entry(EntryType.SHAILAH, "2026-12-14T14:00:00Z")
        assertFalse(allowedAt("2026-12-14T15:00:00Z", sighting, hefsek, mikvah, shailah), "open shailah")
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
