package app.fortyseah.luach.ui.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import app.fortyseah.luach.ui.model.SkyOpening
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.theme.SkyLight
import app.fortyseah.screenkit.pixelsOf
import app.fortyseah.screenkit.usePixels
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.at
import app.fortyseah.zmanim.Arc
import app.fortyseah.zmanim.ArcDot
import app.fortyseah.zmanim.Sky
import app.fortyseah.zmanim.Stretch
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The night's arc at its middle, drawn alone and large, with a zman that has passed and one that has not. */
class SkyPicturesTest {
    private val arc =
        Arc(
            isNight = true,
            Stretch(brooklyn.at("2026-12-28T16:36"), brooklyn.at("2026-12-29T07:20"), passed = 0.5f),
            listOf(ArcDot(0.2f, hasPassed = true, isNext = false), ArcDot(0.8f, hasPassed = false, isNext = true)),
            moon = 0.5f,
        )

    private fun <T> drawn(
        after: Duration,
        read: (Bitmap) -> T,
    ): T =
        whileComposed(
            WIDTH,
            HEIGHT,
            content = {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(arc, SkyOpening(after), ring = null, SKY.getValue(Sky.NIGHT), isRtl = false)
                }
            },
        ) { it.render().usePixels(read) }

    @Test
    fun onlyAZmanThatHasPassedTurnsGoldAndNotBeforeTheMoonComesToIt() {
        fun gold(after: Duration) = drawn(after) { page -> page.pixelsOf(SkyLight.SUN).map { it.x }.toList() }
        assertEquals(emptyList(), gold(Duration.ZERO))
        val lit = gold(SkyOpening.LASTS)
        assertTrue(lit.isNotEmpty() && lit.max() < WIDTH / 2, "$lit")
    }

    @Test
    fun aStarComesOutThenTwinklesThenShinesQuietly() {
        val (across, down) = STARS.last()

        fun brightness(after: Duration) =
            drawn(after) { it.getColor((WIDTH * across).toInt(), (HEIGHT * down / 100).toInt()) ushr 24 }
        val rests = brightness(SkyOpening.LASTS)
        assertEquals(0, brightness(Duration.ZERO))
        assertTrue(rests in 1..<brightness(2475.milliseconds), "$rests")
    }

    private companion object {
        const val WIDTH = 1000
        const val HEIGHT = 500
    }
}
