package app.fortyseah.design

import androidx.compose.foundation.gestures.scrollBy
import app.fortyseah.design.parts.HomePager
import app.fortyseah.design.parts.HomePagerState
import app.fortyseah.design.parts.TabFrame
import app.fortyseah.design.parts.rememberHomePager
import app.fortyseah.screenkit.SampleTab
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.whileComposed
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Pages count from home, a start beyond the reach opens on the last page, Today shows only away from home, and only
 * the page on show is built until a swipe starts. A tap on the tab already on show goes home.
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

    @Test
    fun onlyATapOnTheTabAlreadyOnShowGoesHome() {
        lateinit var pager: HomePagerState
        whileComposed(content = {
            TabFrame(SampleTab.entries, SampleTab.First, {}) { modifier ->
                pager = rememberHomePager(2, 3)
                HomePager(pager, modifier) {}
            }
        }) { scene ->
            val other = scene.tapText(string(SampleTab.Second.label), scene.settle(0))
            assertEquals(2, pager.shown)
            val _ = scene.tapText(string(SampleTab.First.label), other)
            assertEquals(0, pager.shown)
        }
    }
}
