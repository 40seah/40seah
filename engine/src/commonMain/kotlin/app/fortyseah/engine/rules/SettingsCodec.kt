package app.fortyseah.engine.rules

import app.fortyseah.zmanim.Dawn
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.validOrNull

/**
 * The topics of the Custom page, each a heading over its rules, in the order the page lists them. Its times are in
 * the zmanim table.
 */
enum class RuleGroup {
    HEFSEK,
    MIKVAH_NIGHT,
    ONAH,
    ONAH_BEINONIS,
    OR_ZARUA,
    HAFLAGAH,
    YOM_HACHODESH,
    KAVUA,
    PREGNANCY_AND_BIRTH,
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
    /** The question an earlier version left to her rav, if any: his answer still sets the rule. */
    val question: RavQuestion? = null,
    /**
     * What stands in any minhag while he is to be asked each time, or where he noted the app's way before this rule was
     * there: the stricter side, or the app's way of then; null for the value it has.
     */
    private val whileAsked: (HalachicSettings) -> String? = { null },
) {
    fun value(settings: HalachicSettings): String = read(settings)

    /** The option her rav's answer in [settings] sets, or null where he gave none, or leaves the rule as it is. */
    fun answered(settings: HalachicSettings): String? =
        settings.ravAnswers[question]?.let { if (it == RAV_EACH_TIME || it == RAV_NOTED) whileAsked(settings) else it }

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
            question: RavQuestion? = null,
            noinline whileAsked: (E) -> E? = { null },
        ) = Rule(
            "$prefix.$name",
            group,
            enumValues<E>().map { optionKey(it) },
            { optionKey(read(get(it))) },
            { s, v -> put(s, write(get(s), enumValueOf<E>(v.uppercase().replace('-', '_')))) },
            question,
            { s -> whileAsked(read(get(s)))?.let { optionKey(it) } },
        )
    }

    /** The stored form of an enum value: its name in lower case with dashes, such as "sunset-or-candle-lighting". */
    fun optionKey(value: Enum<*>): String = optionKey(value.name)

    /** The stored form of the enum value named [name] in code, such as `DAY_30`. */
    fun optionKey(name: String): String = name.lowercase().replace('_', '-')

    private val sep =
        Section("separation", RuleGroup.MIKVAH_NIGHT, { it.separation }, { s, v: SeparationRules ->
            s.copy(separation = v)
        })
    private val hefsek = sep.under(RuleGroup.HEFSEK)
    private val ves =
        Section("vestos", RuleGroup.KAVUA, { it.vestos }, { s, v: VestosRules -> s.copy(vestos = v) })
    private val onah = ves.under(RuleGroup.ONAH)
    private val beinonis = ves.under(RuleGroup.ONAH_BEINONIS)
    private val orZarua = ves.under(RuleGroup.OR_ZARUA)
    private val haflagah = ves.under(RuleGroup.HAFLAGAH)
    private val hachodesh = ves.under(RuleGroup.YOM_HACHODESH)
    private val life = ves.under(RuleGroup.PREGNANCY_AND_BIRTH)
    private val onahTimes =
        Section("time", RuleGroup.ONAH, { it.onahTimes }, { s, v: OnahTimes -> s.copy(onahTimes = v) })
    private val zmanim = Section("time", RuleGroup.ONAH, { it.time }, { s, v: TimeRules -> s.copy(time = v) })

    /** Every rule, in the order the Custom page lists them within its topics. */
    val rules: List<Rule> =
        listOf(
            hefsek.choice<HefsekEarliestDay>("hefsek-earliest-day", {
                it.hefsekEarliestDay
            }, { r, v -> r.copy(hefsekEarliestDay = v) }),
            hefsek.choice<HefsekAfterSunset>("hefsek-after-sunset", {
                it.hefsekAfterSunset
            }, { r, v -> r.copy(hefsekAfterSunset = v) }),
            hefsek.choice<SightingAfterSunset>("sighting-after-sunset", {
                it.sightingAfterSunset
            }, { r, v -> r.copy(sightingAfterSunset = v) }, RavQuestion.SIGHTING_AFTER_SUNSET),
            hefsek.choice<BedikahFrom>("bedikah-from", {
                it.bedikahFrom
            }, { r, v -> r.copy(bedikahFrom = v) }, RavQuestion.BEDIKAH_BEFORE_SUNRISE, { BedikahFrom.SUNRISE }),
            hefsek.choice<BedikahAfterSunset>("bedikah-after-sunset", {
                it.bedikahAfterSunset
            }, { r, v -> r.copy(bedikahAfterSunset = v) }),
            hefsek.choice<MissedBedikahDay>("missed-bedikah-day", {
                it.missedBedikahDay
            }, { r, v -> r.copy(missedBedikahDay = v) }, RavQuestion.MISSED_BEDIKAH_DAY, { own ->
                MissedBedikahDay.RECOUNT.takeIf { own.withinDays != null }
            }),
            sep.choice<MikvahNightAfterRestDay>("mikvah-night-after-rest-day", {
                it.mikvahNightAfterRestDay
            }, { r, v -> r.copy(mikvahNightAfterRestDay = v) }),
            sep.choice<YomTovForAVisitor>("yom-tov-for-a-visitor", {
                it.yomTovForAVisitor
            }, { r, v -> r.copy(yomTovForAVisitor = v) }, RavQuestion.YOM_TOV_FOR_A_VISITOR, {
                YomTovForAVisitor.WHERE_SHE_IS
            }),
            sep.choice<VestOnahOnMikvahNight>("vest-onah-on-mikvah-night", {
                it.vestOnahOnMikvahNight
            }, { r, v -> r.copy(vestOnahOnMikvahNight = v) }),
            sep.choice<Day31OnMikvahNight>("day-31-on-mikvah-night", {
                it.day31OnMikvahNight
            }, { r, v -> r.copy(day31OnMikvahNight = v) }, RavQuestion.DAY_31_ON_MIKVAH_NIGHT),
            sep.choice<MovedOntoYomTov>("moved-onto-yom-tov", {
                it.movedOntoYomTov
            }, { r, v -> r.copy(movedOntoYomTov = v) }, RavQuestion.MOVED_ONTO_YOM_TOV, { MovedOntoYomTov.MOVES }),
            sep.choice<TishaBavPutOff>("tisha-bav-put-off", {
                it.tishaBavPutOff
            }, { r, v -> r.copy(tishaBavPutOff = v) }, RavQuestion.TISHA_BAV_PUT_OFF),
            onahTimes.choice<OnahEdges>("onah-edges", { it.edges }, { r, v -> r.copy(edges = v) }),
            onahTimes.choice<Kept>("twelve-hours", { it.twelveHours }, { r, v -> r.copy(twelveHours = v) }),
            onah.choice<OnahAfterTravel>("onah-after-travel", {
                it.onahAfterTravel
            }, { r, v -> r.copy(onahAfterTravel = v) }),
            zmanim.choice<Dawn>(
                "dawn",
                { it.dawn },
                { r, v -> r.copy(dawn = v) },
                RavQuestion.EARLY_DAWN,
                // The Sephardi dawn stays, also for the end of mikvah night: a bedikah would count sooner by 19.8°.
                { own -> Dawn.DEGREES_19_8.takeUnless { own == Dawn.SEASONAL_MINUTES_72 } },
            ),
            onah.choice<BeinHashmashosSighting>("bein-hashmashos-onset", {
                it.beinHashmashosSighting
            }, { r, v -> r.copy(beinHashmashosSighting = v) }),
            onah.choice<BedikahBlood>("bedikah-blood", { it.bedikahBlood }, { r, v -> r.copy(bedikahBlood = v) }),
            onah.choice<FindingsSetAVest>(
                "findings-set-a-vest",
                { it.findingsSetAVest },
                { r, v -> r.copy(findingsSetAVest = v) },
                RavQuestion.FINDINGS_SET_A_VEST,
                { FindingsSetAVest.LECHUMRA },
            ),
            onah.choice<OnahRestriction>("during-the-onah", {
                it.onahRestriction
            }, { r, v -> r.copy(onahRestriction = v) }),
            beinonis.choice<BeinonisDays>("onah-beinonis-days", {
                it.onahBeinonisDays
            }, { r, v -> r.copy(onahBeinonisDays = v) }),
            beinonis.choice<Day31Alone>("day-31-alone", {
                it.day31Alone
            }, { r, v -> r.copy(day31Alone = v) }),
            beinonis.choice<VestSpan>("onah-beinonis-length", {
                it.onahBeinonisSpan
            }, { r, v -> r.copy(onahBeinonisSpan = v) }),
            beinonis.choice<LongCycles>("long-cycles", {
                it.onahBeinonisLongCycles
            }, { r, v -> r.copy(onahBeinonisLongCycles = v) }),
            beinonis.choice<LongCyclesAfterAPause>(
                "long-cycles-after-a-pause",
                { it.longCyclesAfterAPause },
                { r, v -> r.copy(longCyclesAfterAPause = v) },
                RavQuestion.LONG_CYCLES_AFTER_A_PAUSE,
                { LongCyclesAfterAPause.KEPT_AGAIN },
            ),
            beinonis.choice<BeinonisBedikahDays>("beinonis-bedikah-days", {
                it.beinonisBedikahDays
            }, { r, v -> r.copy(beinonisBedikahDays = v) }),
            beinonis.choice<BeinonisBedikah>("beinonis-bedikah", {
                it.beinonisBedikah
            }, { r, v -> r.copy(beinonisBedikah = v) }),
            beinonis.choice<ReminderBedikahUntil>("reminder-bedikah-until", {
                it.reminderBedikahUntil
            }, { r, v -> r.copy(reminderBedikahUntil = v) }, RavQuestion.REMINDER_BEDIKAH),
            orZarua.choice<OrZaruaFor>("or-zarua-vestos", { it.orZaruaFor }, { r, v -> r.copy(orZaruaFor = v) }),
            orZarua.choice<OrZaruaBeforeBeinonis>(
                "onah-before-beinonis",
                { it.orZaruaBeforeBeinonis },
                { r, v -> r.copy(orZaruaBeforeBeinonis = v) },
                RavQuestion.ONAH_BEFORE_BEINONIS,
                // After every onset is stricter still.
                { own -> OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET.takeUnless { own == OrZaruaBeforeBeinonis.ALWAYS } },
            ),
            orZarua.choice<Kept>("or-zarua-carried-over", {
                it.orZaruaCarriedOver
            }, { r, v -> r.copy(orZaruaCarriedOver = v) }),
            orZarua.choice<OrZaruaOnMikvahNight>("or-zarua-on-mikvah-night", {
                it.orZaruaOnMikvahNight
            }, { r, v -> r.copy(orZaruaOnMikvahNight = v) }, RavQuestion.OR_ZARUA_ON_MIKVAH_NIGHT),
            haflagah.choice<HaflagahCount>("haflagah-counted", {
                it.haflagahCount
            }, { r, v -> r.copy(haflagahCount = v) }),
            haflagah.choice<HaflagahKept>("longer-interval", { it.haflagahKept }, { r, v -> r.copy(haflagahKept = v) }),
            haflagah.choice<EqualOnahs>("equal-onahs", { it.equalOnahs }, { r, v -> r.copy(equalOnahs = v) }),
            hachodesh.choice<KavuaPastShortMonth>(
                "kavua-past-a-short-month",
                { it.kavuaPastShortMonth },
                { r, v -> r.copy(kavuaPastShortMonth = v) },
                RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH,
                { KavuaPastShortMonth.LECHUMRA },
            ),
            hachodesh.choice<RoshChodeshVest>("rosh-chodesh", {
                it.roshChodeshVest
            }, { r, v -> r.copy(roshChodeshVest = v) }),
            hachodesh.choice<YomHachodeshAfterNewFlow>("yom-hachodesh-after-new-flow", {
                it.yomHachodeshAfterNewFlow
            }, { r, v -> r.copy(yomHachodeshAfterNewFlow = v) }),
            hachodesh.choice<Kept>("yom-hachodesh-carried", {
                it.yomHachodeshDuringFlow
            }, { r, v -> r.copy(yomHachodeshDuringFlow = v) }),
            hachodesh.choice<Kept>("outside-her-cycles", {
                it.outsideHerCycles
            }, { r, v -> r.copy(outsideHerCycles = v) }),
            hachodesh.choice<MissingMonthDay>("missing-30th", {
                it.yomHachodeshMissingDay
            }, { r, v -> r.copy(yomHachodeshMissingDay = v) }),
            ves.choice<VestKavua>("vest-kavua", { it.vestKavua }, { r, v -> r.copy(vestKavua = v) }),
            ves.choice<BesideKavua>("beside-kavua", { it.besideKavua }, { r, v -> r.copy(besideKavua = v) }),
            ves.choice<KavuaUprooting>(
                "kavua-uprooting",
                { it.kavuaUprooting },
                { r, v -> r.copy(kavuaUprooting = v) },
                RavQuestion.UPROOTING_WITHOUT_BEDIKAH,
                { KavuaUprooting.NEEDS_BEDIKAH },
            ),
            ves.choice<KavuaAfterChanges>("kavua-after-changes", {
                it.kavuaAfterChanges
            }, { r, v -> r.copy(kavuaAfterChanges = v) }),
            ves.choice<KavuaWithNoPeriod>("kavua-with-no-period", {
                it.kavuaWithNoPeriod
            }, { r, v -> r.copy(kavuaWithNoPeriod = v) }),
            ves.choice<WeekdayVest>("weekday-vest", {
                it.weekdayVest
            }, { r, v -> r.copy(weekdayVest = v) }, RavQuestion.WEEKDAY_VEST, { WeekdayVest.THREE_PERIODS }),
            ves.choice<SirugVest>("sirug-vest", { it.sirugVest }, { r, v -> r.copy(sirugVest = v) }),
            ves.choice<StepPastTheMonth>("step-past-the-month", {
                it.stepPastTheMonth
            }, { r, v -> r.copy(stepPastTheMonth = v) }),
            life.choice<PregnancyStops>("in-pregnancy", {
                it.pregnancyStops
            }, { r, v -> r.copy(pregnancyStops = v) }),
            life.choice<KavuaMissedInPregnancy>("kavua-missed-in-pregnancy", {
                it.kavuaMissedInPregnancy
            }, { r, v -> r.copy(kavuaMissedInPregnancy = v) }),
            life.choice<EarlyPregnancyBeinonis>("beinonis-in-early-pregnancy", {
                it.beinonisInEarlyPregnancy
            }, { r, v -> r.copy(beinonisInEarlyPregnancy = v) }),
            life.choice<AfterBirth>("kavua-after-birth", { it.afterBirth }, { r, v -> r.copy(afterBirth = v) }),
            life.choice<MonthsAfterBirth>(
                "months-after-a-birth",
                { it.monthsAfterBirth },
                { r, v -> r.copy(monthsAfterBirth = v) },
                RavQuestion.MONTHS_AFTER_A_BIRTH,
                { MonthsAfterBirth.LEAP_MONTH_COUNTED },
            ),
            life.choice<AfterMiscarriage>(
                "after-a-miscarriage",
                { it.afterMiscarriage },
                { r, v -> r.copy(afterMiscarriage = v) },
            ),
            life.choice<KavuaWithin24Months>(
                "kavua-within-24-months",
                { it.kavuaWithin24Months },
                { r, v -> r.copy(kavuaWithin24Months = v) },
                RavQuestion.KAVUA_WITHIN_24_MONTHS,
                { KavuaWithin24Months.LECHUMRA },
            ),
        )

    /** The rule her rav's answer to [question] sets, if it has one. */
    fun ruleFor(question: RavQuestion): Rule? = rules.firstOrNull { it.question == question }

    /**
     * [settings] with her rav's [answers], each setting its question's rule ([Rule.answered]) whatever the
     * minhag's own. One that does not fit its question, such as one a later version dropped, is left out.
     */
    fun withRavAnswers(
        settings: HalachicSettings,
        answers: Map<RavQuestion, String>,
    ): HalachicSettings {
        val answered = settings.copy(ravAnswers = fitting(answers))
        return withValues(answered) { it.answered(answered) }
    }

    /**
     * The [answers] that still fit their question ([answersTo]): one that no longer does is left out. That the app's way
     * stands fits any, as its question may have had no rule then.
     */
    fun fitting(answers: Map<RavQuestion, String>): Map<RavQuestion, String> =
        answers.filter { (question, value) -> value == RAV_NOTED || value in answersTo(question) }

    /** What her rav may answer to [question]: an option of its rule, or that the app's way stands, or each time. */
    fun answersTo(question: RavQuestion): List<String> =
        (ruleFor(question)?.options ?: listOf(RAV_NOTED)) + RAV_EACH_TIME

    /** The rule stored as [key]; throws [IllegalArgumentException] for a key the app lacks. */
    fun rule(key: String): Rule = requireNotNull(rules.firstOrNull { it.key == key }) { "Unknown rule: $key" }

    /** [settings] with each rule that [values] gives a value set to it. */
    fun withValues(
        settings: HalachicSettings,
        values: (Rule) -> String?,
    ): HalachicSettings = rules.fold(settings) { s, rule -> values(rule)?.let { rule.with(s, it) } ?: s }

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
        // A rule her rav answered has no row of Custom's: his answer is stored apart, so taking it back leaves the base.
        return encode(settings) + rules.filterNot { isHerOwn(it, settings) }.associate { it.key to null }
    }

    /** Whether [rule] stands in [settings] as she set it on Custom, not as its base or her rav's answer has it. */
    fun isHerOwn(
        rule: Rule,
        settings: HalachicSettings,
    ): Boolean {
        val base = Presets.of(settings.base)
        val his = withRavAnswers(base, settings.ravAnswers)
        return rule.answered(settings) == null && rule.value(settings) !in setOf(rule.value(base), rule.value(his))
    }

    /** The rules whose value in [settings] is not the one in [other]. */
    fun unlike(
        settings: HalachicSettings,
        other: HalachicSettings,
    ): List<Rule> = rules.filter { it.value(settings) != it.value(other) }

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
        val preset = values[PRESET]?.let { PresetId.of(it) } ?: PresetId.UNSTORED
        if (preset != PresetId.CUSTOM) return Presets.of(preset)
        // A base this version does not know falls back as if none were stored, and the rules she did not edit take its
        // values. An unknown preset still throws: its rules cannot be guessed.
        val base = values[BASE]?.let(PresetId::ofOrNull)?.takeIf { it in PresetId.bases } ?: PresetId.UNSTORED
        return withValues(Presets.custom(base)) { values[it.key] }
    }
}
