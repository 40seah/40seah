package app.fortyseah.luach.ui.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.color
import app.fortyseah.luach.ui.TestApp
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.theme.SkyLight
import app.fortyseah.screenkit.composed
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.zmanim.Sky
import app.fortyseah.zmanim.Today
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The pictures the home screen widgets are made of, read by their pixels. */
class FacePicturesTest {
    private val morning = todayAt("2026-12-29T09:00")

    private fun todayAt(now: String): Today = TestApp(now).openAt().run { atAGlance(now(), brooklyn).today }

    private fun sky(
        today: Today?,
        arc: IntRect? = null,
        isRtl: Boolean = false,
    ) = drawn { skyPicture(today, SIZE, arc, Density(2f), isRtl) }

    private fun icon(
        icon: LineIcon,
        isRtl: Boolean,
    ) = drawn { iconPicture(icon, ICON, isRtl) }

    /** On the desktop there are no pictures before a scene is open. */
    private fun drawn(picture: () -> ImageBitmap): PixelMap = composed { keep -> keep(picture().toPixelMap()) }

    private fun PixelMap.where(holds: (Int, Int) -> Boolean): List<IntOffset> =
        (0..<height).flatMap { y -> (0..<width).filter { x -> holds(x, y) }.map { IntOffset(it, y) } }

    private fun assertSky(
        sky: Sky,
        picture: PixelMap,
    ) {
        val colors = SKY.getValue(sky)
        assertNear(color(colors.top), picture[0, 0], "$sky at the top")
        assertNear(color(colors.foot), picture[SIZE.width - 1, SIZE.height - 1], "$sky at the foot")
    }

    private fun assertNear(
        expected: Color,
        found: Color,
        what: String,
    ) = assertTrue(
        listOf(expected.red - found.red, expected.green - found.green, expected.blue - found.blue)
            .all { abs(it) <= ONE_STEP } && found.alpha == 1f,
        "$what: $found, not $expected",
    )

    @Test
    fun theSkyIsTheHoursFromTopToFoot() {
        Sky.entries.forEach { assertSky(it, sky(morning.copy(sky = it))) }
        assertSky(Sky.SUNSET, sky(null))
    }

    @Test
    fun theArcIsDrawnOnlyInItsPlace() {
        val nights = todayAt("2026-12-29T23:00")
        for (today in listOf(morning, nights)) {
            val plain = sky(today)
            val withArc = sky(today, PLACE)
            val drawn = withArc.where { x, y -> withArc[x, y] != plain[x, y] }
            assertTrue(drawn.isNotEmpty(), "${today.sky}")
            assertEquals(emptyList(), drawn.filterNot(PLACE::contains), "${today.sky}")
        }
        // Without the day there is no arc to draw.
        assertEquals(sky(null).buffer.toList(), sky(null, PLACE).buffer.toList())
    }

    @Test
    fun theMorningsSunIsOnTheRightWhereHeReadsFromTheRight() {
        fun sunAt(isRtl: Boolean): Double {
            val picture = sky(morning, PLACE, isRtl)
            return picture
                .where { x, y -> picture[x, y].toArgb() == color(SkyLight.SUN).toArgb() }
                .map { it.x }
                .average()
        }
        assertTrue(sunAt(isRtl = false) < PLACE.center.x, "${sunAt(false)}")
        assertTrue(sunAt(isRtl = true) > PLACE.center.x, "${sunAt(true)}")
    }

    @Test
    fun anIconIsWhiteAndAMirroredOneTurnsWithTheReading() {
        fun inks(
            icon: LineIcon,
            isRtl: Boolean,
        ) = icon(icon, isRtl).run { where { x, y -> this[x, y].alpha > HALF } }

        val scroll = icon(LineIcon.SCROLL, false)
        assertTrue(scroll.where { x, y -> scroll[x, y] == Color.White }.isNotEmpty())
        assertEquals(inks(LineIcon.SCROLL, false), inks(LineIcon.SCROLL, true))

        val forward = inks(LineIcon.FORWARD, false)
        val turned = inks(LineIcon.FORWARD, true)
        assertNotEquals(forward, turned)
        assertEquals(forward.map { IntOffset(ICON - 1 - it.x, it.y) }.toSet(), turned.toSet())
    }

    private companion object {
        val SIZE = IntSize(400, 400)
        val PLACE = IntRect(60, 120, 340, 300)
        const val ICON = 96
        const val HALF = 0.5f

        /** Of the 255 of a channel, with room for how it is rounded. */
        const val ONE_STEP = 1.5f / 255
    }
}
