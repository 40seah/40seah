package app.fortyseah.zmanim.android

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.widget.iconPicture
import app.fortyseah.luach.ui.widget.skyPicture
import app.fortyseah.store.Store
import app.fortyseah.store.openDriver
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.at
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** The pictures of the widgets, drawn on a phone with no screen open, off the main thread. */
class WidgetPicturesTest : ZmanimPhoneTest() {
    private val size = IntSize(600, 400)
    private val arc = IntRect(100, 100, 500, 300)

    private fun sky(arc: IntRect?): Bitmap {
        val clock = TestClock(brooklyn.at("2026-12-29T08:40"))
        val today =
            onMain {
                LuachModel(
                    Store(openDriver(context, name = null), clock),
                    clock,
                ).today(clock.time, brooklyn, setOf())
            }
        return skyPicture(today, size, arc, Density(context), isRtl = false).asAndroidBitmap()
    }

    @Test
    fun theSkyAndItsArcAreDrawn() {
        val (plain, withArc) = sky(null) to sky(arc)
        assertEquals(listOf(600, 400), listOf(plain.width, plain.height))
        assertEquals(Color.WHITE, plain.getPixel(300, 0) or Color.WHITE, "the sky covers all of it")
        assertNotEquals(plain.getPixel(300, 0), plain.getPixel(300, 399))
        val drawn =
            (0 until 400).sumOf { y ->
                (0 until 600).count { plain.getPixel(it, y) != withArc.getPixel(it, y) }
            }
        assertNotEquals(0, drawn)
    }

    @Test
    fun anIconIsDrawnInWhite() {
        val icon = iconPicture(LineIcon.SCROLL, size = 48, isRtl = false).asAndroidBitmap()
        val pixels = IntArray(48 * 48).also { icon.getPixels(it, 0, 48, 0, 0, 48, 48) }
        assertEquals(setOf(Color.WHITE), pixels.filter { Color.alpha(it) == 0xFF }.toSet())
        assertEquals(Color.TRANSPARENT, pixels.first())
    }
}
