package app.fortyseah.zmanim.ui.model

import app.fortyseah.zmanim.TwilightRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TwilightValueTest {
    @Test
    fun twilightSteps() {
        val minutes = TwilightValue.of(TwilightRule.MinutesAfterSunset(72))
        assertEquals(TwilightRule.MinutesAfterSunset(73), minutes.step(up = true).toRule())
        val degrees = minutes.switchUnit()
        assertEquals(TwilightRule.DegreesBelowHorizon(8.5), degrees.toRule())
        assertEquals(TwilightRule.DegreesBelowHorizon(8.4), degrees.step(up = false).toRule())
        val dawn = TwilightValue.of(TwilightRule.DegreesBelowHorizon(16.1))
        assertEquals(TwilightRule.DegreesBelowHorizon(16.1), dawn.step(up = true).step(up = false).toRule())
        assertEquals("8", TwilightValue.tenths(8.0))
        assertEquals("16.1", TwilightValue.tenths(16.1))
        assertFailsWith<IllegalArgumentException> { TwilightValue(false, 1.0).step(up = false).toRule() }
    }
}
