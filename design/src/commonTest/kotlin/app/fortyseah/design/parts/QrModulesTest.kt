package app.fortyseah.design.parts

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Each phone works out a code of its own, and hands over its squares alike: from the top left, with no margin. */
class QrModulesTest {
    /** A finder, the pattern in three of a code's corners: a dark ring around a light one around a dark square. */
    private val finder = List(FINDER) { y -> List(FINDER) { x -> maxOf(abs(x - 3), abs(y - 3)) != 2 } }

    private fun QrModules.square(
        left: Int,
        top: Int,
    ) = List(FINDER) { y -> List(FINDER) { x -> this[left + x, top + y] } }

    @Test
    fun aCodeHasItsFindersInAllCornersButTheLowerRight() {
        // About as long as the shortest and the longest text the app shows.
        for (length in listOf(90, 430)) {
            val code = qrModules("a".repeat(length))
            assertEquals(1, code.size % 4, "$length: ${code.size} squares")
            val far = code.size - FINDER
            assertEquals(finder, code.square(0, 0), "$length, upper left")
            assertEquals(finder, code.square(far, 0), "$length, upper right")
            assertEquals(finder, code.square(0, far), "$length, lower left")
            assertFalse(finder == code.square(far, far), "$length, lower right")
        }
    }

    private companion object {
        const val FINDER = 7
    }
}
