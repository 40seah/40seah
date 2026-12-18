package app.fortyseah.ui

import app.fortyseah.ui.parts.rememberHomePager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Pages are counted from home, a start beyond the reach opens on the last page, and Today shows only away from home. */
class HomePagerTest {
    @Test
    fun pagesAreCountedFromHome() {
        assertEquals(2, composed { it(rememberHomePager(2, 3).shown) })
        assertEquals(-3, composed { it(rememberHomePager(-9, 3).shown) })
    }

    @Test
    fun todayIsOfferedOnlyAwayFromHome() {
        val pager = composed { it(rememberHomePager(0, 3)) }
        assertNull(pager.toToday(0))
        assertNotNull(pager.toToday(-1))
    }
}
