package app.fortyseah.engine.rules

import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.YomTovDays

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

/** The topics of the Custom card, each its own page of rules, in the order the card lists them. */
enum class RuleGroup {
    TIMES,
    SEPARATION,
    YOM_HACHODESH,
    KAVUA,
}

/**
 * One halachic rule: its stored key, where the Custom card lists it, how it is edited, and how its value is read
 * from and written into [HalachicSettings]. This is the only list of rules: the stored form, the cards, and the
 * names of their texts (`rule_<key>` and `option_<value>` in the string resources) all come from it.
 */
class Rule internal constructor(
    val key: String,
    val group: RuleGroup,
    val kind: RuleKind,
    private val read: (HalachicSettings) -> String,
    private val write: (HalachicSettings, String) -> HalachicSettings,
) {
    /** The stored value in [settings]. */
    fun value(settings: HalachicSettings): String = read(settings)

    /** [settings] with this rule set to [value]; throws [IllegalArgumentException] when it does not parse or fit. */
    fun with(
        settings: HalachicSettings,
        value: String,
    ): HalachicSettings = write(settings, value)
}

/**
 * The stored form of [HalachicSettings]: one string key and value per setting, so each setting is one row of the
 * settings table and one card in Settings. Keys never change meaning once released; a new rule adds a key.
 *
 * Decoding starts from the preset named by [PRESET]. A named preset is fixed, so stored values for its rules are
 * ignored; with Custom every stored value applies and a missing key keeps the Chassidish value.
 *
 * To add a rule: add its field (with its default) to the rules class, then one line to [rules] below, in the
 * order the Custom card lists it, built from the section of its topic (its page on the Custom card). Choice
 * options come from the enum's values; number ranges from the rules class's own constants. Then add the `rule_`
 * and `option_` strings in English, Hebrew and Yiddish. A new topic needs a `group_` string.
 */
object SettingsCodec {
    const val PRESET = "preset"

    /** Builds the rules of one part of [HalachicSettings], typed to that part. */
    private class Section<T>(
        private val prefix: String,
        private val group: RuleGroup,
        private val get: (HalachicSettings) -> T,
        private val put: (HalachicSettings, T) -> HalachicSettings,
    ) {
        /** The same part of the settings, listed under another topic of the Custom card. */
        fun under(group: RuleGroup) = Section(prefix, group, get, put)

        fun <V> rule(
            name: String,
            kind: RuleKind,
            encode: (V) -> String,
            decode: (String) -> V,
            read: (T) -> V,
            write: (T, V) -> T,
        ) = Rule(
            "$prefix.$name",
            group,
            kind,
            { encode(read(get(it))) },
            { s, v -> put(s, write(get(s), decode(v))) },
        )

        fun toggle(
            name: String,
            read: (T) -> Boolean,
            write: (T, Boolean) -> T,
        ) = rule(name, RuleKind.Toggle, { "$it" }, ::bool, read, write)

        fun number(
            name: String,
            range: IntRange,
            read: (T) -> Int,
            write: (T, Int) -> T,
        ) = rule(name, RuleKind.Number(range), { "$it" }, { it.toInt() }, read, write)

        inline fun <reified E : Enum<E>> choice(
            name: String,
            noinline read: (T) -> E,
            noinline write: (T, E) -> T,
        ) = rule(
            name,
            RuleKind.Choice(enumValues<E>().map { optionKey(it) }),
            { optionKey(it) },
            { enumValueOf<E>(it.uppercase().replace('-', '_')) },
            read,
            write,
        )

        fun twilight(
            name: String,
            read: (T) -> TwilightRule,
            write: (T, TwilightRule) -> T,
        ) = rule(name, RuleKind.Twilight, ::encodeTwilight, ::decodeTwilight, read, write)
    }

    /** The stored form of an enum value: its name in lower case with dashes, such as "sunset-or-candle-lighting". */
    fun optionKey(value: Enum<*>): String = value.name.lowercase().replace('_', '-')

    private fun bool(value: String): Boolean =
        when (value) {
            "true" -> true
            "false" -> false
            else -> throw IllegalArgumentException("Not true or false: $value")
        }

    /** "minutes:72" or "degrees:8.5". */
    fun encodeTwilight(rule: TwilightRule): String =
        when (rule) {
            is TwilightRule.DegreesBelowHorizon -> "degrees:${rule.degrees}"
            is TwilightRule.MinutesAfterSunset -> "minutes:${rule.minutes}"
        }

    fun decodeTwilight(value: String): TwilightRule {
        val (kind, amount) = value.split(':', limit = 2).also { require(it.size == 2) { "Bad twilight: $value" } }
        return when (kind) {
            "degrees" -> TwilightRule.DegreesBelowHorizon(amount.toDouble())
            "minutes" -> TwilightRule.MinutesAfterSunset(amount.toInt())
            else -> throw IllegalArgumentException("Bad twilight: $value")
        }
    }

    private val time = Section("time", RuleGroup.TIMES, { it.time }, { s, v: TimeRules -> s.copy(time = v) })
    private val sep =
        Section("separation", RuleGroup.SEPARATION, { it.separation }, { s, v: SeparationRules ->
            s.copy(separation = v)
        })
    private val ves =
        Section("vestos", RuleGroup.KAVUA, { it.vestos }, { s, v: VestosRules -> s.copy(vestos = v) })
    private val hachodesh = ves.under(RuleGroup.YOM_HACHODESH)

    /** Every rule, in the order the Custom card lists them. */
    val rules: List<Rule> =
        listOf(
            time.twilight("nightfall", { it.nightfall }, { r, v -> r.copy(nightfall = v) }),
            time.twilight("havdalah", { it.havdalah }, { r, v -> r.copy(havdalah = v) }),
            time.number("candle-lighting-minutes", TimeRules.CANDLE_LIGHTING_MINUTES, {
                it.candleLightingMinutes
            }, { r, v -> r.copy(candleLightingMinutes = v) }),
            time.choice<YomTovDays>("yom-tov-days", { it.yomTovDays }, { r, v -> r.copy(yomTovDays = v) }),
            sep.number("bedikos-per-day", SeparationRules.BEDIKOS_PER_DAY, {
                it.bedikosPerDay
            }, { r, v -> r.copy(bedikosPerDay = v) }),
            sep.choice<MikvahNightAfterRestDay>("mikvah-night-after-rest-day", {
                it.mikvahNightAfterRestDay
            }, { r, v -> r.copy(mikvahNightAfterRestDay = v) }),
            sep.toggle("shailah-niddah-sets-vestos", {
                it.shailahNiddahSetsVestos
            }, { r, v -> r.copy(shailahNiddahSetsVestos = v) }),
            hachodesh.choice<MissingMonthDay>("yom-hachodesh-missing-day", {
                it.yomHachodeshMissingDay
            }, { r, v -> r.copy(yomHachodeshMissingDay = v) }),
            ves.choice<KavuaActivation>("kavua-activation", {
                it.kavuaActivation
            }, { r, v -> r.copy(kavuaActivation = v) }),
            ves.toggle("suggest-kavua", { it.suggestKavua }, { r, v -> r.copy(suggestKavua = v) }),
        )

    /** The rule stored under [key]. */
    fun rule(key: String): Rule = rules.first { it.key == key }

    /** Every setting key, preset first. */
    val names: List<String> = listOf(PRESET) + rules.map { it.key }

    fun encode(settings: HalachicSettings): Map<String, String> =
        linkedMapOf(PRESET to settings.preset.key) + rules.associate { it.key to it.value(settings) }

    /**
     * Settings from stored values. Unknown keys are ignored, so an older app reads a newer phone's settings. A
     * value that does not parse or is out of range throws [IllegalArgumentException].
     */
    fun decode(values: Map<String, String>): HalachicSettings {
        val preset = values[PRESET]?.let { PresetId.of(it) } ?: PresetId.CHASSIDISH
        val base = Presets.of(preset)
        if (preset != PresetId.CUSTOM) return base
        return rules.fold(base) { settings, rule -> values[rule.key]?.let { rule.with(settings, it) } ?: settings }
    }
}
