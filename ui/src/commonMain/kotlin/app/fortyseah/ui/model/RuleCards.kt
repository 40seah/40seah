package app.fortyseah.ui.model

import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.TwilightRule
import kotlin.math.roundToInt

/** A twilight value split for its editor. */
data class TwilightValue(
    val degrees: Boolean,
    val amount: Double,
) {
    /** The stored form: "minutes:72" or "degrees:8.5". */
    fun encode(): String = if (degrees) "degrees:${tenths(amount)}" else "minutes:${amount.roundToInt()}"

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
            when (val rule = SettingsCodec.decodeTwilight(value)) {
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

/**
 * Every halachic rule, one card each, in the order the Custom card lists them. The rules, their kinds and ranges
 * all come from [SettingsCodec.rules]; this only reads and changes values.
 */
object RuleCards {
    val all: List<Rule> get() = SettingsCodec.rules

    fun of(key: String): Rule = SettingsCodec.rule(key)

    /** The stored value of [key] in [settings]. */
    fun value(
        settings: HalachicSettings,
        key: String,
    ): String = of(key).value(settings)

    /**
     * [settings] with [key] set to [value], or null when the value is out of range or clashes with another rule
     * (for example missing-entries days below the longest minimum days plus seven). Only Custom can change.
     */
    fun change(
        settings: HalachicSettings,
        key: String,
        value: String,
    ): HalachicSettings? {
        if (!settings.isEditable) return null
        return try {
            of(key).with(settings, value)
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IndexOutOfBoundsException) {
            null
        }
    }
}
