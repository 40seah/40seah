package app.fortyseah.engine.rules

import app.fortyseah.engine.time.validOrNull

/**
 * The topics of the Custom page, each a heading over its rules, in the order the page lists them. Its times are in
 * the zmanim table (ADR 0040).
 */
enum class RuleGroup {
    SEPARATION,
    YOM_HACHODESH,
    KAVUA,
}

/**
 * The only list of rules: the stored form, the cards and the `rule_<key>` and `option_<value>` text names all come
 * from it. Each rule is a choice of [options], each a stored value such as "sunset".
 */
class Rule internal constructor(
    val key: String,
    val group: RuleGroup,
    val options: List<String>,
    private val read: (HalachicSettings) -> String,
    private val write: (HalachicSettings, String) -> HalachicSettings,
) {
    fun value(settings: HalachicSettings): String = read(settings)

    /** [settings] with this rule set to [value]; throws [IllegalArgumentException] when it does not parse or fit. */
    fun with(
        settings: HalachicSettings,
        value: String,
    ): HalachicSettings = write(settings, value)
}

/**
 * One key per setting; keys never change meaning once released. A named preset ignores stored values; Custom
 * applies them over [BASE], and stores only the rules that differ from it. To add a rule, see docs/HELPERS.md.
 */
object SettingsCodec {
    const val PRESET = "preset"

    /** The named preset Custom was started from. */
    const val BASE = "custom-base"

    /** Builds the rules of one part of [HalachicSettings], typed to that part. */
    private class Section<T>(
        private val prefix: String,
        private val group: RuleGroup,
        private val get: (HalachicSettings) -> T,
        private val put: (HalachicSettings, T) -> HalachicSettings,
    ) {
        /** The same part of the settings, listed under another topic of the Custom page. */
        fun under(group: RuleGroup) = Section(prefix, group, get, put)

        inline fun <reified E : Enum<E>> choice(
            name: String,
            noinline read: (T) -> E,
            noinline write: (T, E) -> T,
        ) = Rule(
            "$prefix.$name",
            group,
            enumValues<E>().map { optionKey(it) },
            { optionKey(read(get(it))) },
            { s, v -> put(s, write(get(s), enumValueOf<E>(v.uppercase().replace('-', '_')))) },
        )
    }

    /** The stored form of an enum value: its name in lower case with dashes, such as "sunset-or-candle-lighting". */
    fun optionKey(value: Enum<*>): String = value.name.lowercase().replace('_', '-')

    private val sep =
        Section("separation", RuleGroup.SEPARATION, { it.separation }, { s, v: SeparationRules ->
            s.copy(separation = v)
        })
    private val ves =
        Section("vestos", RuleGroup.KAVUA, { it.vestos }, { s, v: VestosRules -> s.copy(vestos = v) })
    private val hachodesh = ves.under(RuleGroup.YOM_HACHODESH)

    /** Every rule, in the order the Custom page lists them. */
    val rules: List<Rule> =
        listOf(
            sep.choice<MikvahNightAfterRestDay>("mikvah-night-after-rest-day", {
                it.mikvahNightAfterRestDay
            }, { r, v -> r.copy(mikvahNightAfterRestDay = v) }),
            hachodesh.choice<MissingMonthDay>("yom-hachodesh-missing-day", {
                it.yomHachodeshMissingDay
            }, { r, v -> r.copy(yomHachodeshMissingDay = v) }),
            ves.choice<KavuaActivation>("kavua-activation", {
                it.kavuaActivation
            }, { r, v -> r.copy(kavuaActivation = v) }),
        )

    fun rule(key: String): Rule = rules.first { it.key == key }

    /**
     * [settings] with the rule [key] set to [value], or null when the value does not parse or is out of range. Only
     * Custom can change.
     */
    fun change(
        settings: HalachicSettings,
        key: String,
        value: String,
    ): HalachicSettings? {
        if (!settings.isEditable) return null
        return validOrNull { rule(key).with(settings, value) }
    }

    /**
     * The rows that store [settings]. A named preset writes only itself, so Custom's rows wait for her; Custom has
     * none (null) for a rule like its base's, so a correction to the base reaches her.
     */
    fun rows(settings: HalachicSettings): Map<String, String?> {
        if (!settings.isEditable) return mapOf(PRESET to settings.preset.key)
        val base = encode(Presets.of(settings.base))
        return encode(settings).mapValues { (key, value) ->
            value.takeIf { key == PRESET || key == BASE || base[key] != value }
        }
    }

    /** Every setting key, preset and base first. */
    val names: List<String> = listOf(PRESET, BASE) + rules.map { it.key }

    fun encode(settings: HalachicSettings): Map<String, String> =
        linkedMapOf(PRESET to settings.preset.key, BASE to settings.base.key) +
            rules.associate { it.key to it.value(settings) }

    /**
     * Settings from stored values. Unknown keys are ignored, so an older app reads a newer phone's settings. A
     * value that does not parse or is out of range throws [IllegalArgumentException].
     */
    fun decode(values: Map<String, String>): HalachicSettings {
        val preset = values[PRESET]?.let { PresetId.of(it) } ?: PresetId.DEFAULT
        if (preset != PresetId.CUSTOM) return Presets.of(preset)
        // A base this version does not know falls back to the default, and the rules she did not edit take its
        // values. An unknown preset still throws: its rules cannot be guessed.
        val base = values[BASE]?.let(PresetId::ofOrNull)?.takeIf { it in PresetId.bases } ?: PresetId.DEFAULT
        return rules.fold(Presets.custom(base)) { settings, rule ->
            values[rule.key]?.let { rule.with(settings, it) } ?: settings
        }
    }
}
