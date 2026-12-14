package app.fortyseah.ui.model

import kotlin.test.Test
import kotlin.test.assertEquals

class TwilightValueTest {
    @Test
    fun twilightSteps() {
        val minutes = TwilightValue.parse("minutes:72")
        assertEquals("minutes:73", minutes.step(up = true).encode())
        val degrees = minutes.switchUnit()
        assertEquals("degrees:8.5", degrees.encode())
        assertEquals("degrees:8.4", degrees.step(up = false).encode())
        assertEquals("degrees:16.1", TwilightValue.parse("degrees:16.1").encode())
        assertEquals("degrees:8", TwilightValue(true, 8.0).encode())
    }
}
