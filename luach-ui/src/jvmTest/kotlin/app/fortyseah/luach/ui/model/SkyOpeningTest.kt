package app.fortyseah.luach.ui.model

import app.fortyseah.luach.ui.today.STARS
import app.fortyseah.luach.ui.today.TWINKLING
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class SkyOpeningTest {
    private val moments = (0L..SkyOpening.LASTS.inWholeMilliseconds).map { it.milliseconds }

    /** Every part of the opening [after] so long, with every star and twinkle of the picture. */
    private fun parts(after: Duration) =
        with(SkyOpening(after)) {
            listOf(way, lit(1f), glow) + STARS.indices.map(::out) + (0..<TWINKLING).map(::twinkle)
        }

    @Test
    fun everyPartStartsFromNothingAndIsOverAtTheEnd() {
        assertEquals(setOf(0f), parts(Duration.ZERO).toSet())
        assertEquals(setOf(1f), parts(SkyOpening.LASTS).toSet())
    }

    @Test
    fun theSunNeverGoesBackAndSlowsAsItArrives() {
        val steps = moments.map { SkyOpening(it).way }.zipWithNext { from, to -> to - from }
        assertTrue(steps.all { it >= 0 })
        val moving = steps.filter { it > 0 }
        assertTrue(moving.last() < moving.first() / 10, "${moving.first()} to ${moving.last()}")
    }

    @Test
    fun aDotLightsAsTheSunPassesItAndNotBefore() =
        listOf(0.1f, 0.5f, 0.9f).forEach { share ->
            val lights = moments.first { SkyOpening(it).lit(share) > 0 }
            assertEquals(share, SkyOpening(lights).way, absoluteTolerance = 0.01f)
        }

    /** The dot of the zman it is now, whose place may come out a hair past the sun's. */
    @Test
    fun aDotWhereTheSunComesToRestLightsToo() = assertEquals(1f, SkyOpening(SkyOpening.LASTS).lit(1.001f))
}
