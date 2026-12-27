package app.fortyseah.shell

import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.screenkit.MIDWAY_FRAMES
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.topmost
import app.fortyseah.screenkit.whileComposed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** How a page of a made-up back stack comes and goes. */
class PageMotionTest {
    /** How far across [OVER] stands midway through opening, at rest, and midway through closing, if still drawn. */
    private fun aPageOpensAndCloses(
        rtl: Boolean = false,
        lessMotion: Boolean = false,
        pagesSlide: Boolean = false,
    ): List<Float?> {
        val stack = BackStack("root")
        return whileComposed(
            rtl = rtl,
            content = {
                CompositionLocalProvider(LocalReduceMotion provides lessMotion) {
                    val motion = pageMotion(pagesSlide)
                    NavDisplay(stack.pages, onBack = {}) { NavEntry(it, metadata = motion) { _ -> ListRow(it) } }
                }
            },
        ) { scene ->
            fun across() = scene.topmost(OVER)?.positionInRoot?.x
            var time = scene.settle(0)
            stack.push(OVER)
            time = scene.settle(time, MIDWAY_FRAMES)
            val opening = across()
            time = scene.settle(time)
            val open = across()
            stack.close(OVER)
            scene.settle(time, MIDWAY_FRAMES)
            listOf(opening, open, across())
        }
    }

    @Test
    fun aPageSlidesInFromTheEndOfTheLineAndBackOutToIt() {
        val (opening, open, closing) = aPageOpensAndCloses().map { assertNotNull(it) }
        assertTrue(opening > open && closing > open, "$opening, $open, $closing")
        val (openingRtl, openRtl, closingRtl) = aPageOpensAndCloses(rtl = true).map { assertNotNull(it) }
        assertTrue(openingRtl < openRtl && closingRtl < openRtl, "right to left: $openingRtl, $openRtl, $closingRtl")
    }

    @Test
    fun withLessMotionAPageOpensAndClosesAtOnce() {
        val (opening, open, closing) = aPageOpensAndCloses(lessMotion = true)
        assertEquals(assertNotNull(open), opening)
        assertNull(closing)
    }

    @Test
    fun whereThePhonesPagesAlreadySlideNoSlideIsAdded() {
        // Navigation 3's own motion on the desktop, where this runs, is none.
        val (opening, open, closing) = aPageOpensAndCloses(pagesSlide = true)
        assertEquals(assertNotNull(open), opening)
        assertNull(closing)
    }

    private companion object {
        const val OVER = "over"
    }
}
