package app.fortyseah.ui.model

import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.decodeTwilight
import app.fortyseah.engine.time.storedTwilight
import kotlin.math.roundToInt

/** A twilight value split for its editor. */
data class TwilightValue(
    val degrees: Boolean,
    val amount: Double,
) {
    /** The stored form, unchecked, so the settings can turn down a value out of range. */
    fun encode(): String = storedTwilight(degrees, if (degrees) tenths(amount) else "${amount.roundToInt()}")

    /** One step up or down: a minute, or a tenth of a degree. */
    fun step(up: Boolean): TwilightValue {
        val delta = if (degrees) 0.1 else 1.0
        val next = (amount + if (up) delta else -delta)
        return copy(amount = (next * 10).roundToInt() / 10.0)
    }

    /** The other unit, starting from a usual value for it. */
    fun switchUnit(): TwilightValue =
        if (degrees) TwilightValue(false, DEFAULT_MINUTES) else TwilightValue(true, DEFAULT_DEGREES)

    companion object {
        const val DEFAULT_MINUTES = 72.0
        const val DEFAULT_DEGREES = 8.5

        fun parse(value: String): TwilightValue =
            when (val rule = decodeTwilight(value)) {
                is TwilightRule.DegreesBelowHorizon -> TwilightValue(true, rule.degrees)
                is TwilightRule.MinutesAfterSunset -> TwilightValue(false, rule.minutes.toDouble())
            }

        /** "8.5", "16.1" or "8": a tenth of a degree is as fine as the setting goes. */
        fun tenths(amount: Double): String {
            val t = (amount * 10).roundToInt()
            return if (t % 10 == 0) "${t / 10}" else "${t / 10}.${kotlin.math.abs(t % 10)}"
        }
    }
}
