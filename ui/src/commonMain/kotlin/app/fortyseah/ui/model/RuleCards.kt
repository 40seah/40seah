package app.fortyseah.ui.model

import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.SettingsCodec
import kotlin.math.roundToInt

/** How a rule's card edits its value. */
sealed interface RuleKind {
    /** On or off: "true" or "false". */
    data object Toggle : RuleKind

    /** A whole number in [range]. */
    data class Number(
        val range: IntRange,
    ) : RuleKind

    /** One of [options], each a stored value such as "sunset". */
    data class Choice(
        val options: List<String>,
    ) : RuleKind

    /** Minutes after sunset or degrees below the horizon: "minutes:72" or "degrees:8.5". */
    data object Twilight : RuleKind
}

/** The three groups of rules on the Custom card. */
enum class RuleGroup {
    TIMES,
    SEPARATION,
    VESTOS,
}

/** One rule's card: the settings key it edits, where it is listed and how it is edited. */
data class RuleCard(
    val key: String,
    val group: RuleGroup,
    val kind: RuleKind,
)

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

        fun parse(value: String): TwilightValue {
            val (kind, amount) = value.split(':', limit = 2)
            return TwilightValue(kind == "degrees", amount.toDouble())
        }

        /** "8.5", "16.1" or "8": a tenth of a degree is as fine as the setting goes. */
        fun tenths(amount: Double): String {
            val t = (amount * 10).roundToInt()
            return if (t % 10 == 0) "${t / 10}" else "${t / 10}.${kotlin.math.abs(t % 10)}"
        }
    }
}

/** Every halachic rule, one card each, in the order the Custom card lists them. */
object RuleCards {
    private val onOff = RuleKind.Toggle

    val all: List<RuleCard> =
        listOf(
            RuleCard("time.nightfall", RuleGroup.TIMES, RuleKind.Twilight),
            RuleCard("time.havdalah", RuleGroup.TIMES, RuleKind.Twilight),
            RuleCard("time.candle-lighting-minutes", RuleGroup.TIMES, RuleKind.Number(0..90)),
            RuleCard("time.night-begins", RuleGroup.TIMES, RuleKind.Choice(listOf("sunset", "nightfall"))),
            RuleCard(
                "time.yom-tov-days",
                RuleGroup.TIMES,
                RuleKind.Choice(listOf("by-place", "one-day-israel", "two-days-diaspora")),
            ),
            RuleCard("time.use-elevation", RuleGroup.TIMES, onOff),
            RuleCard("separation.minimum-days", RuleGroup.SEPARATION, RuleKind.Number(1..12)),
            RuleCard("separation.minimum-days-after-restart", RuleGroup.SEPARATION, RuleKind.Number(1..12)),
            RuleCard(
                "separation.hefsek-deadline",
                RuleGroup.SEPARATION,
                RuleKind.Choice(listOf("sunset", "sunset-or-candle-lighting")),
            ),
            RuleCard("separation.bedikos-per-day", RuleGroup.SEPARATION, RuleKind.Number(0..4)),
            RuleCard("separation.missing-entries-after-days", RuleGroup.SEPARATION, RuleKind.Number(0..60)),
            RuleCard("separation.shailah-niddah-sets-vestos", RuleGroup.SEPARATION, onOff),
            RuleCard("vestos.onah-beinonis", RuleGroup.VESTOS, onOff),
            RuleCard("vestos.onah-beinonis-day-31", RuleGroup.VESTOS, onOff),
            RuleCard("vestos.onah-beinonis-span", RuleGroup.VESTOS, RuleKind.Choice(listOf("onah", "full-day"))),
            RuleCard("vestos.haflagah", RuleGroup.VESTOS, onOff),
            RuleCard(
                "vestos.haflagah-kept",
                RuleGroup.VESTOS,
                RuleKind.Choice(listOf("last-interval", "until-passed")),
            ),
            RuleCard("vestos.yom-hachodesh", RuleGroup.VESTOS, onOff),
            RuleCard(
                "vestos.yom-hachodesh-missing-day",
                RuleGroup.VESTOS,
                RuleKind.Choice(listOf("skip", "first-of-following-month")),
            ),
            RuleCard("vestos.or-zarua", RuleGroup.VESTOS, onOff),
            RuleCard("vestos.or-zarua-on-day-31", RuleGroup.VESTOS, onOff),
            RuleCard("vestos.veses-kavua", RuleGroup.VESTOS, onOff),
            RuleCard("vestos.kavua-matches", RuleGroup.VESTOS, RuleKind.Number(2..5)),
            RuleCard("vestos.kavua-uproot-misses", RuleGroup.VESTOS, RuleKind.Number(1..5)),
            RuleCard("vestos.kavua-same-onah", RuleGroup.VESTOS, onOff),
            RuleCard("vestos.onah-beinonis-with-kavua", RuleGroup.VESTOS, onOff),
            RuleCard(
                "vestos.bein-hashmashos-sighting",
                RuleGroup.VESTOS,
                RuleKind.Choice(listOf("as-classified", "both-onahs")),
            ),
            RuleCard("vestos.sighting-in-seven-days-sets-vestos", RuleGroup.VESTOS, onOff),
            RuleCard(
                "vestos.onah-restriction",
                RuleGroup.VESTOS,
                RuleKind.Choice(listOf("relations", "relations-and-affection")),
            ),
        )

    fun of(key: String): RuleCard = all.first { it.key == key }

    /** The stored value of [key] in [settings]. */
    fun value(
        settings: HalachicSettings,
        key: String,
    ): String = SettingsCodec.encode(settings).getValue(key)

    /**
     * [settings] with [key] set to [value], or null when the value is out of range or clashes with another rule
     * (for example missing-entries days below the minimum days plus seven). Only Custom can change.
     */
    fun change(
        settings: HalachicSettings,
        key: String,
        value: String,
    ): HalachicSettings? {
        if (!settings.isEditable) return null
        return try {
            SettingsCodec.decode(SettingsCodec.encode(settings) + (key to value))
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IndexOutOfBoundsException) {
            null
        }
    }
}
