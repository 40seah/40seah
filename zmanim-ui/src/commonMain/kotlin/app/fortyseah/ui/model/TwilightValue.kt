package app.fortyseah.ui.model

import app.fortyseah.engine.time.STEPS_PER_DEGREE
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.roundToTenth
import kotlin.math.roundToInt

/** A twilight value split for its editor. */
data class TwilightValue(
    val degrees: Boolean,
    val amount: Double,
) {
    /** The twilight it gives; throws [IllegalArgumentException] when out of range, so the editor can turn it down. */
    fun toRule(): TwilightRule =
        if (degrees) {
            TwilightRule.DegreesBelowHorizon(amount.roundToTenth())
        } else {
            TwilightRule.MinutesAfterSunset(amount.roundToInt())
        }

    /** One step up or down: a minute, or a tenth of a degree. */
    fun step(up: Boolean): TwilightValue {
        val delta = if (degrees) 1 / STEPS_PER_DEGREE else 1.0
        return copy(amount = (amount + if (up) delta else -delta).roundToTenth())
    }

    /** The other unit, starting from a usual value for it. */
    fun switchUnit(): TwilightValue =
        if (degrees) TwilightValue(false, DEFAULT_MINUTES) else TwilightValue(true, DEFAULT_DEGREES)

    companion object {
        const val DEFAULT_MINUTES = TimeRules.RABBEINU_TAM_MINUTES.toDouble()
        const val DEFAULT_DEGREES = 8.5

        fun of(rule: TwilightRule): TwilightValue =
            when (rule) {
                is TwilightRule.DegreesBelowHorizon -> TwilightValue(true, rule.degrees)
                is TwilightRule.MinutesAfterSunset -> TwilightValue(false, rule.minutes.toDouble())
            }

        /** "8.5", "16.1" or "8": a tenth of a degree is as fine as the setting goes. */
        fun tenths(amount: Double): String {
            val tenth = amount.roundToTenth()
            return if (tenth % 1.0 == 0.0) "${tenth.roundToInt()}" else "$tenth"
        }
    }
}
