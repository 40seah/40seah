package app.fortyseah.zmanim.android

import android.view.Surface
import app.fortyseah.testing.PhoneTest
import app.fortyseah.zmanim.FULL_CIRCLE
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which way Android's own arithmetic has the phone point, however he holds it. */
class AndroidCompassTest : PhoneTest() {
    /**
     * What the sensor says of a phone turned [heading] degrees clockwise from north and then lifted by its top [lifted]
     * degrees, 0 lying flat and 90 upright, with its body turned [side] degrees counterclockwise in his hand.
     */
    private fun held(
        heading: Double,
        lifted: Double,
        side: Double = 0.0,
    ): FloatArray {
        val (sinTurn, cosTurn) = halfOf(-heading)
        val (sinLift, cosLift) = halfOf(lifted)
        val (sinSide, cosSide) = halfOf(side)
        // The three turns, about the sky, the screen's width and the screen's own middle, as one quaternion.
        val x = cosTurn * sinLift
        val y = sinTurn * sinLift
        val z = sinTurn * cosLift
        val w = cosTurn * cosLift
        return floatArrayOf(
            (x * cosSide + y * sinSide).toFloat(),
            (y * cosSide - x * sinSide).toFloat(),
            (z * cosSide + w * sinSide).toFloat(),
            (w * cosSide - z * sinSide).toFloat(),
        )
    }

    private fun halfOf(degrees: Double) = Math.toRadians(degrees / 2).let { sin(it) to cos(it) }

    private fun assertPoints(
        heading: Double,
        rotation: FloatArray,
        screenTurn: Int,
        how: String,
    ) {
        val degrees = magneticDegrees(rotation, screenTurn).mod(FULL_CIRCLE.toFloat())
        assertEquals(heading.toFloat(), degrees, 0.5f, "$heading degrees, $how")
    }

    @Test
    fun itPointsWhereHeLooksFlatTiltedUprightAndPastUpright() {
        for (heading in listOf(5.0, 90.0, 200.0, 355.0)) {
            for (lifted in listOf(0.0, 40.0, 59.0, 62.0, 90.0, 119.0, 121.0, 150.0)) {
                assertPoints(heading, held(heading, lifted), Surface.ROTATION_0, "lifted $lifted")
            }
        }
    }

    @Test
    fun aPhoneHeldUpOnItsSidePointsWhereHeLooksThoughItsScreenDoesNotTurn() =
        assertPoints(200.0, held(200.0, 90.0, side = 90.0), Surface.ROTATION_0, "upright on its side")

    @Test
    fun aTurnedScreenPointsWhereItsOwnTopDoes() {
        val turns = mapOf(Surface.ROTATION_90 to 90.0, Surface.ROTATION_180 to 180.0, Surface.ROTATION_270 to 270.0)
        for ((turn, side) in turns) {
            for (lifted in listOf(0.0, 40.0, 100.0)) {
                assertPoints(200.0, held(200.0, lifted, side), turn, "its body turned $side, lifted $lifted")
            }
        }
    }
}
