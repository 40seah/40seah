package app.fortyseah.luach.ui.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** When a compass is told as one that may be off. The fields are the earth's of 2026, rounded. */
class CompassCheckTest {
    private val check = CompassCheck(NEW_YORK)

    private fun isOff(
        felt: MagneticField,
        earth: MagneticField = NEW_YORK,
    ) = CompassCheck(earth).isOff(felt, isUnset = false, Duration.ZERO)

    @Test
    fun withNothingNearItIsNotOffNorthOrSouthOfTheEquator() {
        for (earth in listOf(NEW_YORK, MELBOURNE)) assertFalse(isOff(earth, earth), "$earth")
    }

    @Test
    fun theFewMicroteslasOfAnyRoomAreNotTold() {
        for (few in listOf(-3f, 3f)) {
            assertFalse(isOff(NEW_YORK.copy(east = few)))
            assertFalse(isOff(NEW_YORK.copy(north = NEW_YORK.north + few)))
            assertFalse(isOff(NEW_YORK.copy(down = NEW_YORK.down + few)))
        }
    }

    @Test
    fun aRoomWhereTheFieldIsAFifthTooWeakIsTold() =
        assertTrue(isOff(NEW_YORK.copy(north = NEW_YORK.north * 0.8f, down = NEW_YORK.down * 0.8f)))

    @Test
    fun whileTheDialStillTurnsBackFromMetalItIsOffThoughTheFieldIsAsStrongAsTheEarths() =
        // The needle's north is 45 degrees from where the dial still has it.
        assertTrue(isOff(NEW_YORK.copy(east = 14.8f, north = 14.8f)))

    @Test
    fun whereTheEarthPullsTheNeedleLessLessMetalIsTold() {
        val metal = 7f
        assertFalse(isOff(NEW_YORK.copy(down = NEW_YORK.down + metal)))
        assertTrue(isOff(JOHANNESBURG.copy(down = JOHANNESBURG.down + metal), JOHANNESBURG))
    }

    @Test
    fun aCompassThatIsNotSetIsOffWithNoMetalNear() =
        assertTrue(CompassCheck(NEW_YORK).isOff(NEW_YORK, isUnset = true, Duration.ZERO))

    @Test
    fun aChangeIsToldOnceItHasLastedASecond() {
        val metal = NEW_YORK.copy(east = 40f)

        fun at(
            time: Duration,
            felt: MagneticField,
        ) = check.isOff(felt, isUnset = false, time)
        assertFalse(at(5.seconds, NEW_YORK))
        assertFalse(at(5_100.milliseconds, metal), "a quick turn of the phone")
        assertFalse(at(5_300.milliseconds, NEW_YORK))
        assertFalse(at(6_200.milliseconds, metal), "counted from the last time it was right")
        assertTrue(at(6_300.milliseconds, metal))
        assertTrue(at(7.seconds, NEW_YORK), "not right at once")
        assertFalse(at(7_300.milliseconds, NEW_YORK))
    }

    private companion object {
        val NEW_YORK = MagneticField(east = 0f, north = 21f, down = 46.5f)
        val MELBOURNE = MagneticField(east = 0f, north = 21.8f, down = -55.7f)
        val JOHANNESBURG = MagneticField(east = 0f, north = 13.3f, down = -24.5f)
    }
}
