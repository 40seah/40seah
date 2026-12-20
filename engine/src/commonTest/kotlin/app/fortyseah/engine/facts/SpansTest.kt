package app.fortyseah.engine.facts

import kotlin.test.Test
import kotlin.test.assertEquals

class SpansTest {
    private fun List<IntRange>.joined() = joinTouching({ it.first }, { it.last }) { r, end -> r.first..end }

    @Test
    fun spansThatMeetOrOverlapAreJoinedInOrder() {
        // Out of order; 1..3 and 3..5 meet at one point; 7..8 lies inside 6..10; 12..13 stands apart.
        assertEquals(listOf(1..5, 6..10, 12..13), listOf(12..13, 3..5, 6..10, 1..3, 7..8).joined())
        assertEquals(emptyList(), emptyList<IntRange>().joined())
    }
}
