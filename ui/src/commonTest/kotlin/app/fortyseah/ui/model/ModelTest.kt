package app.fortyseah.ui.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class AutoSaveTest {
    @Test
    fun countsDownAndSavesAtZero() {
        var a = AutoSave(10.seconds)
        assertTrue(a.running)
        assertEquals(10, a.secondsShown)
        a = a.advance(2500.milliseconds)
        assertEquals(8, a.secondsShown)
        assertEquals(0.25f, a.progress)
        a = a.advance(7500.milliseconds)
        assertTrue(a.saved)
        assertFalse(a.running)
    }

    @Test
    fun aTapPausesForGoodAndOnlySubmitSaves() {
        var a = AutoSave(10.seconds).advance(3.seconds).pause()
        assertFalse(a.running)
        assertNull(a.secondsShown)
        a = a.advance(30.seconds).leaveApp()
        assertFalse(a.saved)
        assertTrue(a.submit().saved)
    }

    @Test
    fun leavingTheAppSavesOnlyWhileCounting() {
        assertTrue(AutoSave(10.seconds).leaveApp().saved)
        assertFalse(AutoSave(null).leaveApp().saved)
    }

    @Test
    fun offMeansSubmitOnly() {
        val a = AutoSave(null)
        assertTrue(a.paused)
        assertFalse(a.advance(1.seconds).saved)
    }

    @Test
    fun durationFollowsTheSettingAndTheAccessibilityTimeout() {
        assertEquals(10.seconds, AutoSave.durationFor(null))
        assertEquals(20.seconds, AutoSave.durationFor(20))
        assertNull(AutoSave.durationFor(0))
        assertEquals(30.seconds, AutoSave.durationFor(10) { it * 3 })
        // The platform can lengthen the countdown, never shorten it.
        assertEquals(10.seconds, AutoSave.durationFor(10) { it / 2 })
        assertEquals(Duration.ZERO, AutoSave(10.seconds).advance(10.seconds).elapsed - 10.seconds)
    }
}

class HebrewNumeralsTest {
    @Test
    fun daysOfTheMonth() {
        assertEquals("א׳", hebrewNumeral(1))
        assertEquals("י׳", hebrewNumeral(10))
        assertEquals("י״א", hebrewNumeral(11))
        assertEquals("ט״ו", hebrewNumeral(15))
        assertEquals("ט״ז", hebrewNumeral(16))
        assertEquals("כ״ט", hebrewNumeral(29))
        assertEquals("ל׳", hebrewNumeral(30))
    }

    @Test
    fun yearsLeaveOutTheThousands() {
        assertEquals("תשפ״ז", hebrewNumeral(5787))
        assertEquals("תת״ק", hebrewNumeral(900))
    }
}

class RingGeometryTest {
    @Test
    fun segmentsStartAtTheTopAndFilledDrawLast() {
        val arcs = ringArcs(Ring.Segments(Tone.SEVEN_DAYS, 7, 2), rtl = false)
        assertEquals(7, arcs.size)
        assertEquals(listOf(false, false, false, false, false, true, true), arcs.map { it.filled })
        val first = arcs.first { it.filled }
        assertEquals(-86f, first.startAngle)
        assertEquals(360f / 7 - 8f, first.sweepAngle, 0.001f)
    }

    @Test
    fun rightToLeftMirrorsAcrossTheVerticalAxis() {
        val ltr = ringArcs(Ring.Segments(Tone.NIDDAH, 5, 1), rtl = false).first { it.filled }
        val rtl = ringArcs(Ring.Segments(Tone.NIDDAH, 5, 1), rtl = true).first { it.filled }
        // The first segment ends just short of twelve o'clock (270, the same as -90) and runs toward eleven.
        assertEquals(270f - 4f, rtl.startAngle + rtl.sweepAngle, 0.001f)
        assertEquals(ltr.sweepAngle, rtl.sweepAngle)
    }

    @Test
    fun countdownDrawsTrackThenWhatIsLeft() {
        val arcs = ringArcs(Ring.Countdown(0.25f), rtl = false)
        assertEquals(listOf(RingArc(-90f, 360f, false), RingArc(-90f, 90f, true)), arcs)
        assertEquals(1, ringArcs(Ring.Countdown(0f), rtl = false).size)
    }

    @Test
    fun solidIsOneFullArc() {
        assertEquals(listOf(RingArc(-90f, 360f, true)), ringArcs(Ring.Solid(Tone.ONAH), rtl = true))
    }
}
