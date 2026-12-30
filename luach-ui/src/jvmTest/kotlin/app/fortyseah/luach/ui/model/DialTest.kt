package app.fortyseah.luach.ui.model

import kotlin.test.Test
import kotlin.test.assertEquals

/** How the compass's dial turns, and on which side a mark is said to be. */
class DialTest {
    @Test
    fun theDialGoesPastNorthTheShortWay() {
        assertEquals(361f, turnedTo(359f, 1f))
        assertEquals(-1f, turnedTo(1f, 359f))
        assertEquals(725f, turnedTo(715f, 5f), "however often it went around")
        assertEquals(90f, turnedTo(90f, 90f))
    }

    @Test
    fun aMarkIsOnTheSideThePhoneLeavesItOn() {
        assertEquals(Side.AHEAD, sideOf(90.0, 100f))
        assertEquals(Side.AHEAD, sideOf(5.0, 355f))
        assertEquals(Side.RIGHT, sideOf(90.0, 79f), "a little off is not ahead")
        assertEquals(Side.LEFT, sideOf(90.0, 101f), "nor on the other side")
        assertEquals(Side.RIGHT, sideOf(90.0, 0f))
        assertEquals(Side.LEFT, sideOf(90.0, 180f))
        assertEquals(Side.BEHIND, sideOf(90.0, 270f))
    }
}
