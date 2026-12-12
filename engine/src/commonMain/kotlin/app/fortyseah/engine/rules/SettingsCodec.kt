package app.fortyseah.engine.rules

import app.fortyseah.engine.time.NightBegins
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.YomTovDays

/**
 * The stored form of [HalachicSettings]: one string key and value per setting, so each setting is one row of the
 * settings table and one card in Settings. Keys never change meaning once released; a new rule adds a key.
 *
 * Decoding starts from the preset named by [PRESET]. A named preset is fixed, so stored values for its rules are
 * ignored; with Custom every stored value applies and a missing key keeps the Standard Ashkenazi value.
 */
object SettingsCodec {
    const val PRESET = "preset"

    private class Key(
        val name: String,
        val read: (HalachicSettings) -> String,
        val write: (HalachicSettings, String) -> HalachicSettings,
    )

    private fun time(
        name: String,
        read: (TimeRules) -> String,
        write: (TimeRules, String) -> TimeRules,
    ) = Key("time.$name", { read(it.time) }, { s, v -> s.copy(time = write(s.time, v)) })

    private fun sep(
        name: String,
        read: (SeparationRules) -> String,
        write: (SeparationRules, String) -> SeparationRules,
    ) = Key("separation.$name", { read(it.separation) }, { s, v -> s.copy(separation = write(s.separation, v)) })

    private fun ves(
        name: String,
        read: (VestosRules) -> String,
        write: (VestosRules, String) -> VestosRules,
    ) = Key("vestos.$name", { read(it.vestos) }, { s, v -> s.copy(vestos = write(s.vestos, v)) })

    private inline fun <reified E : Enum<E>> enumOf(value: String): E = enumValueOf(value.uppercase().replace('-', '_'))

    private fun Enum<*>.key(): String = name.lowercase().replace('_', '-')

    private fun bool(value: String): Boolean =
        when (value) {
            "true" -> true
            "false" -> false
            else -> throw IllegalArgumentException("Not true or false: $value")
        }

    private fun twilight(rule: TwilightRule): String =
        when (rule) {
            is TwilightRule.DegreesBelowHorizon -> "degrees:${rule.degrees}"
            is TwilightRule.MinutesAfterSunset -> "minutes:${rule.minutes}"
        }

    private fun twilight(value: String): TwilightRule {
        val (kind, amount) = value.split(':', limit = 2).also { require(it.size == 2) { "Bad twilight: $value" } }
        return when (kind) {
            "degrees" -> TwilightRule.DegreesBelowHorizon(amount.toDouble())
            "minutes" -> TwilightRule.MinutesAfterSunset(amount.toInt())
            else -> throw IllegalArgumentException("Bad twilight: $value")
        }
    }

    private val keys: List<Key> =
        listOf(
            time("nightfall", { twilight(it.nightfall) }, { r, v -> r.copy(nightfall = twilight(v)) }),
            time("havdalah", { twilight(it.havdalah) }, { r, v -> r.copy(havdalah = twilight(v)) }),
            time("candle-lighting-minutes", {
                "${it.candleLightingMinutes}"
            }, { r, v -> r.copy(candleLightingMinutes = v.toInt()) }),
            time("night-begins", { it.nightBegins.key() }, { r, v -> r.copy(nightBegins = enumOf<NightBegins>(v)) }),
            time("yom-tov-days", { it.yomTovDays.key() }, { r, v -> r.copy(yomTovDays = enumOf<YomTovDays>(v)) }),
            time("use-elevation", { "${it.useElevation}" }, { r, v -> r.copy(useElevation = bool(v)) }),
            sep(
                "minimum-days",
                { "${it.minimumDaysBeforeHefsek}" },
                { r, v -> r.copy(minimumDaysBeforeHefsek = v.toInt()) },
            ),
            sep("minimum-days-after-restart", {
                "${it.minimumDaysAfterRestart}"
            }, { r, v -> r.copy(minimumDaysAfterRestart = v.toInt()) }),
            sep(
                "hefsek-deadline",
                { it.hefsekDeadline.key() },
                { r, v -> r.copy(hefsekDeadline = enumOf<HefsekDeadline>(v)) },
            ),
            sep("bedikos-per-day", { "${it.bedikosPerDay}" }, { r, v -> r.copy(bedikosPerDay = v.toInt()) }),
            sep("missing-entries-after-days", {
                "${it.missingEntriesAfterDays}"
            }, { r, v -> r.copy(missingEntriesAfterDays = v.toInt()) }),
            sep("shailah-niddah-sets-vestos", {
                "${it.shailahNiddahSetsVestos}"
            }, { r, v -> r.copy(shailahNiddahSetsVestos = bool(v)) }),
            ves("onah-beinonis", { "${it.onahBeinonis}" }, { r, v -> r.copy(onahBeinonis = bool(v)) }),
            ves("onah-beinonis-day-31", { "${it.onahBeinonisDay31}" }, { r, v -> r.copy(onahBeinonisDay31 = bool(v)) }),
            ves("onah-beinonis-span", {
                it.onahBeinonisSpan.key()
            }, { r, v -> r.copy(onahBeinonisSpan = enumOf<OnahBeinonisSpan>(v)) }),
            ves("haflagah", { "${it.haflagah}" }, { r, v -> r.copy(haflagah = bool(v)) }),
            ves("haflagah-kept", { it.haflagahKept.key() }, { r, v -> r.copy(haflagahKept = enumOf<HaflagahKept>(v)) }),
            ves("yom-hachodesh", { "${it.yomHachodesh}" }, { r, v -> r.copy(yomHachodesh = bool(v)) }),
            ves("yom-hachodesh-missing-day", { it.yomHachodeshMissingDay.key() }, { r, v ->
                r.copy(yomHachodeshMissingDay = enumOf<MissingMonthDay>(v))
            }),
            ves("or-zarua", { "${it.orZarua}" }, { r, v -> r.copy(orZarua = bool(v)) }),
            ves("or-zarua-on-day-31", { "${it.orZaruaOnDay31}" }, { r, v -> r.copy(orZaruaOnDay31 = bool(v)) }),
            ves("veses-kavua", { "${it.vesesKavua}" }, { r, v -> r.copy(vesesKavua = bool(v)) }),
            ves("kavua-matches", { "${it.kavuaMatches}" }, { r, v -> r.copy(kavuaMatches = v.toInt()) }),
            ves(
                "kavua-uproot-misses",
                { "${it.kavuaUprootMisses}" },
                { r, v -> r.copy(kavuaUprootMisses = v.toInt()) },
            ),
            ves("kavua-same-onah", { "${it.kavuaSameOnah}" }, { r, v -> r.copy(kavuaSameOnah = bool(v)) }),
            ves(
                "onah-beinonis-with-kavua",
                { "${it.onahBeinonisWithKavua}" },
                { r, v -> r.copy(onahBeinonisWithKavua = bool(v)) },
            ),
            ves("bein-hashmashos-sighting", { it.beinHashmashosSighting.key() }, { r, v ->
                r.copy(beinHashmashosSighting = enumOf<BeinHashmashosSighting>(v))
            }),
            ves("sighting-in-seven-days-sets-vestos", { "${it.sightingInSevenDaysSetsVestos}" }, { r, v ->
                r.copy(sightingInSevenDaysSetsVestos = bool(v))
            }),
            ves(
                "onah-restriction",
                { it.onahRestriction.key() },
                { r, v -> r.copy(onahRestriction = enumOf<OnahRestriction>(v)) },
            ),
        )

    /** Every setting key, preset first. */
    val names: List<String> = listOf(PRESET) + keys.map { it.name }

    fun encode(settings: HalachicSettings): Map<String, String> =
        linkedMapOf(PRESET to settings.preset.key) + keys.associate { it.name to it.read(settings) }

    /**
     * Settings from stored values. Unknown keys are ignored, so an older app reads a newer phone's settings. A
     * value that does not parse or is out of range throws [IllegalArgumentException].
     */
    fun decode(values: Map<String, String>): HalachicSettings {
        val preset = values[PRESET]?.let { PresetId.of(it) } ?: PresetId.STANDARD_ASHKENAZI
        val base = Presets.of(preset)
        if (preset != PresetId.CUSTOM) return base
        return keys.fold(base) { settings, key -> values[key.name]?.let { key.write(settings, it) } ?: settings }
    }
}
