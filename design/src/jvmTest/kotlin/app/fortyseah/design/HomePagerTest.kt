package app.fortyseah.design

import androidx.compose.foundation.gestures.scrollBy
import app.fortyseah.design.parts.HomePager
import app.fortyseah.design.parts.HomePagerState
import app.fortyseah.design.parts.rememberHomePager
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.whileComposed
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Pages count from home, a start beyond the reach opens on the last page, Today shows only away from home, and only
 * the page on show is built until a swipe starts.
 */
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

    @Test
    fun openingBuildsOnlyThePageOnShowAndASwipeBuildsTheNext() {
        val built = mutableSetOf<Int>()
        lateinit var pager: HomePagerState
        whileComposed(100, 100, content = {
            pager = rememberHomePager(0, 3)
            HomePager(pager) { built += it }
        }) { scene ->
            assertEquals(setOf(0), built)
            runBlocking { pager.pager.scrollBy(10f) }
            scene.render().close()
            assertEquals(setOf(0, 1), built)
        }
    }
}
