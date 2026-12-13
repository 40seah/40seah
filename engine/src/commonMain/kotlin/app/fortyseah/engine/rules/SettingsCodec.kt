package app.fortyseah.engine.rules

import app.fortyseah.engine.time.DayOnahEnd
import app.fortyseah.engine.time.DayOnahStart
import app.fortyseah.engine.time.NightBegins
import app.fortyseah.engine.time.NightOnahEnd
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
    ONAH_BEINONIS,
    HAFLAGAH,
    YOM_HACHODESH,
    OR_ZARUA,
    KAVUA,
    OTHER_VESTOS,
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

    /**
     * [settings] with this rule set to [value]; throws [IllegalArgumentException] when it does not parse or fit,
     * alone or with the other rules.
     */
    fun with(
        settings: HalachicSettings,
        value: String,
    ): HalachicSettings = write(settings, value).also { it.separation.requireConsistent() }

    /** The same, unchecked against the other rules, while decoding sets them one at a time. */
    internal fun withAlone(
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
        Section("vestos", RuleGroup.OTHER_VESTOS, { it.vestos }, { s, v: VestosRules -> s.copy(vestos = v) })
    private val beinonis = ves.under(RuleGroup.ONAH_BEINONIS)
    private val haflagah = ves.under(RuleGroup.HAFLAGAH)
    private val hachodesh = ves.under(RuleGroup.YOM_HACHODESH)
    private val orZarua = ves.under(RuleGroup.OR_ZARUA)
    private val kavua = ves.under(RuleGroup.KAVUA)

    /** Every rule, in the order the Custom card lists them. */
    val rules: List<Rule> =
        listOf(
            time.twilight("nightfall", { it.nightfall }, { r, v -> r.copy(nightfall = v) }),
            time.twilight("havdalah", { it.havdalah }, { r, v -> r.copy(havdalah = v) }),
            time.number("candle-lighting-minutes", TimeRules.CANDLE_LIGHTING_MINUTES, {
                it.candleLightingMinutes
            }, { r, v -> r.copy(candleLightingMinutes = v) }),
            time.choice<NightBegins>("night-begins", { it.nightBegins }, { r, v -> r.copy(nightBegins = v) }),
            time.choice<DayOnahStart>("day-onah-starts", { it.dayOnahStarts }, { r, v -> r.copy(dayOnahStarts = v) }),
            time.choice<DayOnahEnd>("day-onah-ends", { it.dayOnahEnds }, { r, v -> r.copy(dayOnahEnds = v) }),
            time.choice<NightOnahEnd>("night-onah-ends", { it.nightOnahEnds }, { r, v -> r.copy(nightOnahEnds = v) }),
            time.toggle("twelve-hour-onah", { it.twelveHourOnah }, { r, v -> r.copy(twelveHourOnah = v) }),
            time.choice<YomTovDays>("yom-tov-days", { it.yomTovDays }, { r, v -> r.copy(yomTovDays = v) }),
            time.toggle("use-elevation", { it.useElevation }, { r, v -> r.copy(useElevation = v) }),
            sep.number("minimum-days", SeparationRules.MINIMUM_DAYS, {
                it.minimumDaysBeforeHefsek
            }, { r, v -> r.copy(minimumDaysBeforeHefsek = v) }),
            sep.number("minimum-days-after-restart", SeparationRules.MINIMUM_DAYS, {
                it.minimumDaysAfterRestart
            }, { r, v -> r.copy(minimumDaysAfterRestart = v) }),
            sep.number("minimum-days-after-shailah", SeparationRules.MINIMUM_DAYS, {
                it.minimumDaysAfterShailah
            }, { r, v -> r.copy(minimumDaysAfterShailah = v) }),
            sep.choice<HefsekDeadline>(
                "hefsek-deadline",
                { it.hefsekDeadline },
                { r, v -> r.copy(hefsekDeadline = v) },
            ),
            sep.number("bedikos-per-day", SeparationRules.BEDIKOS_PER_DAY, {
                it.bedikosPerDay
            }, { r, v -> r.copy(bedikosPerDay = v) }),
            sep.choice<MikvahNightOnFast>("mikvah-night-on-fast", {
                it.mikvahNightOnFast
            }, { r, v -> r.copy(mikvahNightOnFast = v) }),
            sep.choice<MikvahNightAfterRestDay>("mikvah-night-after-rest-day", {
                it.mikvahNightAfterRestDay
            }, { r, v -> r.copy(mikvahNightAfterRestDay = v) }),
            sep.toggle("separated-while-shailah-pending", {
                it.separatedWhileShailahPending
            }, { r, v -> r.copy(separatedWhileShailahPending = v) }),
            sep.toggle("warn-missing-bedikah", {
                it.warnMissingBedikah
            }, { r, v -> r.copy(warnMissingBedikah = v) }),
            sep.number("missing-entries-after-days", SeparationRules.MISSING_ENTRIES_DAYS, {
                it.missingEntriesAfterDays
            }, { r, v -> r.copy(missingEntriesAfterDays = v) }),
            sep.toggle("shailah-niddah-sets-vestos", {
                it.shailahNiddahSetsVestos
            }, { r, v -> r.copy(shailahNiddahSetsVestos = v) }),
            beinonis.toggle("onah-beinonis", { it.onahBeinonis }, { r, v -> r.copy(onahBeinonis = v) }),
            beinonis.toggle(
                "onah-beinonis-day-30",
                { it.onahBeinonisDay30 },
                { r, v -> r.copy(onahBeinonisDay30 = v) },
            ),
            beinonis.toggle(
                "onah-beinonis-day-31",
                { it.onahBeinonisDay31 },
                { r, v -> r.copy(onahBeinonisDay31 = v) },
            ),
            beinonis.toggle(
                "onah-beinonis-on-date",
                { it.onahBeinonisOnDate },
                { r, v -> r.copy(onahBeinonisOnDate = v) },
            ),
            beinonis.choice<OnahBeinonisSpan>("onah-beinonis-span", {
                it.onahBeinonisSpan
            }, { r, v -> r.copy(onahBeinonisSpan = v) }),
            beinonis.choice<OnahBeinonisSpan>("onah-beinonis-day-31-span", {
                it.onahBeinonisDay31Span
            }, { r, v -> r.copy(onahBeinonisDay31Span = v) }),
            beinonis.choice<LongCycles>("onah-beinonis-long-cycles", {
                it.onahBeinonisLongCycles
            }, { r, v -> r.copy(onahBeinonisLongCycles = v) }),
            haflagah.toggle("haflagah", { it.haflagah }, { r, v -> r.copy(haflagah = v) }),
            haflagah.choice<HaflagahCount>(
                "haflagah-count",
                { it.haflagahCount },
                { r, v -> r.copy(haflagahCount = v) },
            ),
            haflagah.choice<HaflagahKept>("haflagah-kept", { it.haflagahKept }, { r, v -> r.copy(haflagahKept = v) }),
            hachodesh.toggle("yom-hachodesh", { it.yomHachodesh }, { r, v -> r.copy(yomHachodesh = v) }),
            hachodesh.choice<OnahBeinonisSpan>("yom-hachodesh-span", {
                it.yomHachodeshSpan
            }, { r, v -> r.copy(yomHachodeshSpan = v) }),
            hachodesh.choice<MissingMonthDay>("yom-hachodesh-missing-day", {
                it.yomHachodeshMissingDay
            }, { r, v -> r.copy(yomHachodeshMissingDay = v) }),
            hachodesh.choice<HachodeshDuringFlow>("yom-hachodesh-during-flow", {
                it.yomHachodeshDuringFlow
            }, { r, v -> r.copy(yomHachodeshDuringFlow = v) }),
            orZarua.toggle("or-zarua", { it.orZarua }, { r, v -> r.copy(orZarua = v) }),
            orZarua.choice<OrZaruaFor>("or-zarua-for", { it.orZaruaFor }, { r, v -> r.copy(orZaruaFor = v) }),
            orZarua.toggle("or-zarua-before-beinonis", {
                it.orZaruaBeforeBeinonis
            }, { r, v -> r.copy(orZaruaBeforeBeinonis = v) }),
            orZarua.toggle("or-zarua-on-day-31", { it.orZaruaOnDay31 }, { r, v -> r.copy(orZaruaOnDay31 = v) }),
            orZarua.toggle("or-zarua-waived-on-mikvah-night", {
                it.orZaruaWaivedOnMikvahNight
            }, { r, v -> r.copy(orZaruaWaivedOnMikvahNight = v) }),
            kavua.toggle("veses-kavua", { it.vesesKavua }, { r, v -> r.copy(vesesKavua = v) }),
            kavua.choice<KavuaActivation>("kavua-activation", {
                it.kavuaActivation
            }, { r, v -> r.copy(kavuaActivation = v) }),
            kavua.toggle("suggest-kavua", { it.suggestKavua }, { r, v -> r.copy(suggestKavua = v) }),
            kavua.number("kavua-matches", VestosRules.KAVUA_MATCHES, {
                it.kavuaMatches
            }, { r, v -> r.copy(kavuaMatches = v) }),
            kavua.number("kavua-uproot-misses", VestosRules.KAVUA_UPROOT_MISSES, {
                it.kavuaUprootMisses
            }, { r, v -> r.copy(kavuaUprootMisses = v) }),
            kavua.toggle("kavua-same-onah", { it.kavuaSameOnah }, { r, v -> r.copy(kavuaSameOnah = v) }),
            kavua.toggle("kavua-first-sighting-same-onah", {
                it.kavuaFirstSightingSameOnah
            }, { r, v -> r.copy(kavuaFirstSightingSameOnah = v) }),
            kavua.toggle("dilug-crosses-month", { it.dilugCrossesMonth }, { r, v -> r.copy(dilugCrossesMonth = v) }),
            kavua.toggle("kavua-early-period-is-miss", {
                it.kavuaEarlyPeriodIsMiss
            }, { r, v -> r.copy(kavuaEarlyPeriodIsMiss = v) }),
            kavua.toggle("kavua-returns-after-one", {
                it.kavuaReturnsAfterOne
            }, { r, v -> r.copy(kavuaReturnsAfterOne = v) }),
            kavua.toggle("other-vestos-with-kavua", {
                it.otherVestosWithKavua
            }, { r, v -> r.copy(otherVestosWithKavua = v) }),
            kavua.toggle("onah-beinonis-with-kavua", {
                it.onahBeinonisWithKavua
            }, { r, v -> r.copy(onahBeinonisWithKavua = v) }),
            ves.choice<BeinHashmashosSighting>("bein-hashmashos-sighting", {
                it.beinHashmashosSighting
            }, { r, v -> r.copy(beinHashmashosSighting = v) }),
            ves.toggle("sighting-in-seven-days-sets-vestos", {
                it.sightingInSevenDaysSetsVestos
            }, { r, v -> r.copy(sightingInSevenDaysSetsVestos = v) }),
            ves.number("skip-days-after-sighting", VestosRules.SKIP_DAYS, {
                it.skipDaysAfterSighting
            }, { r, v -> r.copy(skipDaysAfterSighting = v) }),
            ves.choice<BedikahOnOnah>("bedikah-on-onah", { it.bedikahOnOnah }, { r, v -> r.copy(bedikahOnOnah = v) }),
            ves.choice<BedikahOnOnah>("bedikah-on-irregular", {
                it.bedikahOnIrregular
            }, { r, v -> r.copy(bedikahOnIrregular = v) }),
            ves.toggle("bedikah-on-day-31", { it.bedikahOnDay31 }, { r, v -> r.copy(bedikahOnDay31 = v) }),
            ves.choice<PregnancyStops>(
                "pregnancy-stops",
                { it.pregnancyStops },
                { r, v -> r.copy(pregnancyStops = v) },
            ),
            ves.choice<AfterBirth>("after-birth", { it.afterBirth }, { r, v -> r.copy(afterBirth = v) }),
            kavua.toggle("no-kavua-within-24-months-of-birth", {
                it.noKavuaWithin24MonthsOfBirth
            }, { r, v -> r.copy(noKavuaWithin24MonthsOfBirth = v) }),
            ves.choice<SightingWhileStopped>("sighting-while-stopped", {
                it.sightingWhileStopped
            }, { r, v -> r.copy(sightingWhileStopped = v) }),
            ves.choice<OnahRestriction>("onah-restriction", {
                it.onahRestriction
            }, { r, v -> r.copy(onahRestriction = v) }),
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
        return rules
            .fold(base) { settings, rule -> values[rule.key]?.let { rule.withAlone(settings, it) } ?: settings }
            .also { it.separation.requireConsistent() }
    }
}
