package app.fortyseah.store

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class HlcTest {
    @Test
    fun textRoundTripsAndSortsLikeTheClock() {
        val values =
            listOf(
                Hlc(0, 0),
                Hlc(5, 99_999),
                Hlc(1_733_000_000_000, 0),
                Hlc(1_733_000_000_000, 7),
                Hlc(1_733_000_000_001, 0),
            )
        values.forEach { assertEquals(it, Hlc.parse(it.encode())) }
        assertEquals(values, values.shuffled().sorted())
        assertEquals(values.map { it.encode() }, values.map { it.encode() }.shuffled().sorted())
    }

    @Test
    fun badTextIsRefused() {
        listOf("", "1:2", "001733000000000-00000", "00173300000000x:00000").forEach {
            assertFailsWith<IllegalArgumentException> { Hlc.parse(it) }
        }
    }

    @Test
    fun keepsIncreasingWhenTheWallClockStepsBack() {
        var wall = 1_000L
        val clock = HybridLogicalClock({ wall })
        val a = clock.next()
        wall = 500
        val b = clock.next()
        val c = clock.next()
        wall = 2_000
        val d = clock.next()
        assertTrue(a < b && b < c && c < d)
        assertEquals(Hlc(1_000, 2), c)
        assertEquals(Hlc(2_000, 0), d)
    }

    @Test
    fun movesPastAValueFromAPhoneWithAClockAhead() {
        val clock = HybridLogicalClock({ 1_000L })
        clock.observe(Hlc(9_000, 4))
        assertEquals(Hlc(9_000, 5), clock.last)
        assertTrue(clock.next() > Hlc(9_000, 4))
    }

    @Test
    fun counterOverflowBorrowsAMillisecond() {
        val clock = HybridLogicalClock({ 10L }, Hlc(10, Hlc.MAX_COUNTER))
        assertEquals(Hlc(11, 0), clock.next())
    }

    @Test
    fun tiesBreakByDeviceId() {
        assertTrue(Version(Hlc(5, 0), "b") > Version(Hlc(5, 0), "a"))
        assertTrue(Version(Hlc(5, 1), "a") > Version(Hlc(5, 0), "b"))
    }
}
