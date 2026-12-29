package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.fortyseah.calendar.ui.CalendarChoices
import app.fortyseah.calendar.ui.calendarName
import app.fortyseah.data.OFFERED_SHITOS
import app.fortyseah.design.parts.ActionRow
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.GroupedChoices
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.RowFrame
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.SectionTitle
import app.fortyseah.design.parts.ToggleRow
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.text.dateLineOrNull
import app.fortyseah.design.text.named
import app.fortyseah.design.text.onOff
import app.fortyseah.design.text.title
import app.fortyseah.diagnostics.AdvancedSection
import app.fortyseah.diagnostics.FullReport
import app.fortyseah.diagnostics.ReportPage
import app.fortyseah.diagnostics.ReportTexts
import app.fortyseah.diagnostics.ReportedApp
import app.fortyseah.diagnostics.reportPrompt
import app.fortyseah.engine.rules.BesideKavua
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavLine
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.openForRav
import app.fortyseah.places.PlaceLookup
import app.fortyseah.shell.LanguageChoices
import app.fortyseah.shell.SettingsPage
import app.fortyseah.shell.languageName
import app.fortyseah.shell.res.section_help
import app.fortyseah.shell.res.settings_replace
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.extras.AboutCard
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.editedFromBase
import app.fortyseah.ui.model.hasOwnTimes
import app.fortyseah.ui.model.ownCard
import app.fortyseah.ui.model.setByRav
import app.fortyseah.ui.model.timesDiffer
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.rememberCalendarView
import app.fortyseah.ui.rememberFlag
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.rememberNotificationPrefs
import app.fortyseah.ui.rememberShitos
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.res.auto_save_explain
import app.fortyseah.ui.res.auto_save_off
import app.fortyseah.ui.res.auto_save_seconds
import app.fortyseah.ui.res.custom_base
import app.fortyseah.ui.res.custom_base_note
import app.fortyseah.ui.res.custom_based_on
import app.fortyseah.ui.res.custom_reset
import app.fortyseah.ui.res.custom_reset_confirm
import app.fortyseah.ui.res.custom_reset_text
import app.fortyseah.ui.res.custom_reset_title
import app.fortyseah.ui.res.group_times
import app.fortyseah.ui.res.kavua_accept
import app.fortyseah.ui.res.kavua_automatic
import app.fortyseah.ui.res.kavua_cancels_beinonis
import app.fortyseah.ui.res.kavua_cancels_beinonis_from_day_30
import app.fortyseah.ui.res.kavua_explain
import app.fortyseah.ui.res.kavua_explain_ask_rav
import app.fortyseah.ui.res.kavua_ignore
import app.fortyseah.ui.res.kavua_in_doubt
import app.fortyseah.ui.res.kavua_in_effect
import app.fortyseah.ui.res.kavua_none
import app.fortyseah.ui.res.kavua_stop
import app.fortyseah.ui.res.kavua_suggested
import app.fortyseah.ui.res.kavua_uprooted
import app.fortyseah.ui.res.lookup_offline
import app.fortyseah.ui.res.lookup_offline_note
import app.fortyseah.ui.res.lookup_phone_note
import app.fortyseah.ui.res.minhag_rule_searched
import app.fortyseah.ui.res.minhag_times_line
import app.fortyseah.ui.res.minhag_times_text
import app.fortyseah.ui.res.minhag_times_title
import app.fortyseah.ui.res.option_lechumra
import app.fortyseah.ui.res.past_count
import app.fortyseah.ui.res.report_ai_end
import app.fortyseah.ui.res.report_mail_end
import app.fortyseah.ui.res.report_prompt_app
import app.fortyseah.ui.res.report_prompt_end
import app.fortyseah.ui.res.section_general
import app.fortyseah.ui.res.section_halacha
import app.fortyseah.ui.res.section_places
import app.fortyseah.ui.res.section_privacy
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_kavua_to_review
import app.fortyseah.ui.res.zman_custom_confirm
import app.fortyseah.ui.res.zman_custom_text
import app.fortyseah.ui.res.zman_custom_title
import app.fortyseah.ui.text.kavuaText
import app.fortyseah.ui.tour.Tour
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.ui.CalendarTimeRows
import app.fortyseah.zmanim.ui.ZmanimCard
import app.fortyseah.zmanim.ui.ZmanimSettingsPage
import app.fortyseah.zmanim.ui.text.measureText
import app.fortyseah.zmanim.ui.text.title
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.shell.res.Res as ShellRes

/** The Settings tab: one row per setting, each opening its own card. */
@Composable
fun SettingsScreen(
    model: AppModel,
    platform: Platform,
    modifier: Modifier = Modifier,
) {
    val revision = model.revision
    SettingsPage({ model.settingsFound(it) }, model.pages::open, modifier) {
        val open = { kind: CardKind -> { model.pages.open(kind) } }

        @Composable
        fun Opens(
            kind: CardKind,
            value: String? = null,
            detail: String? = null,
        ) = CardRow(kind, value, detail, open(kind))

        Section(stringResource(Res.string.section_general)) {
            if (model.offers(CardKind.LANGUAGE)) {
                CardRow(CardKind.LANGUAGE, languageName(platform.language), onClick = open(CardKind.LANGUAGE))
            }
            Opens(CardKind.CALENDAR, calendarName(model.rememberCalendarView().hebrew))
            Opens(CardKind.AUTO_SAVE, autoSaveText(model.settings.autoSaveSeconds()))
            Opens(CardKind.BEDIKOS, onOff(!model.rememberHalachic().bedikos.keepsNone))
        }
        Section(stringResource(Res.string.section_halacha)) {
            PresetRow(model, open(CardKind.MINHAG))
            Opens(CardKind.ZMANIM)
            val review = remember(revision) { model.calendar.kavuahs().suggestions }.size
            Opens(
                CardKind.KAVUA,
                stringResource(Res.string.settings_kavua_to_review, review.toString()).takeIf { review > 0 },
            )
            val asks = remember(revision) { model.calendar.ravQuestions().size }
            Opens(CardKind.RAV, asks.toString().takeIf { asks > 0 })
            PastPeriodsRow(model, open(CardKind.PAST_PERIODS))
        }
        Section(stringResource(Res.string.section_places)) {
            LocationRow(model, open(CardKind.WHERE))
            Opens(CardKind.PLACE_LOOKUP, model.lookupName(model.locations.placeLookup))
        }
        Section(stringResource(Res.string.section_reminders)) {
            val prefs = model.rememberNotificationPrefs()
            Opens(CardKind.NOTIFICATIONS)
            Opens(CardKind.SHABBOS, onOff(prefs.on(ReminderKind.REST_STATUS)))
            Opens(CardKind.DISCREET, onOff(prefs.discreet))
        }
        Section(stringResource(Res.string.section_privacy)) {
            Opens(CardKind.APP_LOCK, onOff(model.rememberFlag(Flag.APP_LOCK)))
            if (model.offers(CardKind.BACKUP)) {
                // While backup is on, the row says when it last ran; otherwise On or Off.
                val record = remember(revision) { platform.backupRecord() }
                Opens(CardKind.BACKUP, onOff(record != null), record?.let { backupLastText(it, short = true) })
            }
            if (model.offers(CardKind.SHARING)) Opens(CardKind.SHARING)
            if (model.offers(CardKind.EXPORT)) Opens(CardKind.EXPORT)
            if (model.offers(CardKind.DELETED)) Opens(CardKind.DELETED)
        }
        Section(stringResource(ShellRes.string.section_help)) {
            Opens(CardKind.HOW_TO)
            if (model.offers(CardKind.TOUR)) Opens(CardKind.TOUR)
            Opens(CardKind.SOURCES)
            Opens(CardKind.TERMS)
        }
        Section(null) { Opens(CardKind.ABOUT, platform.appVersion) }
        AdvancedSection()
    }
}

/** A row that opens a card, with the card's title and icon. */
@Composable
internal fun CardRow(
    kind: CardKind,
    value: String? = null,
    detail: String? = null,
    onClick: (() -> Unit)?,
) = ListRow(stringResource(kind.title), icon = kind.icon, detail = detail, value = value, onClick = onClick)

/** The rules row, naming the preset; [onClick] opens it. */
@Composable
private fun PresetRow(
    model: AppModel,
    onClick: () -> Unit,
) {
    val preset = model.rememberHalachic().preset
    CardRow(CardKind.MINHAG, presetName(preset), onClick = onClick)
}

/** The Past periods row, with how many are saved; [onClick] opens it. */
@Composable
private fun PastPeriodsRow(
    model: AppModel,
    onClick: () -> Unit,
) = CardRow(
    CardKind.PAST_PERIODS,
    stringResource(Res.string.past_count, remember(model.revision) { model.records.sightingCount() }.toString()),
    onClick = onClick,
)

/** The card on top, drawn over the tabs. */
@Composable
fun SettingCard(
    card: Card,
    model: AppModel,
    platform: Platform,
) {
    val back = { model.pages.closeCard(card) }
    // Past periods has its own Save button, an entry's place its own title, the tour its steps: each draws its page.
    if (card == CardKind.PAST_PERIODS) return PastPeriodsCard(model, onBack = back, onDone = back)
    if (card == CardKind.ENTRY_PLACE) return EntryPlacePage(model, onBack = back)
    if (card == CardKind.TOUR) return Tour(model, onClose = back)
    CardPage(stringResource(card.title), back) {
        when (card) {
            CardKind.LANGUAGE -> {
                LanguageChoices(platform)
            }

            CardKind.MINHAG -> {
                MinhagCard(model)
            }

            is Card.SearchedRule -> {
                MinhagCard(model, card.key)
            }

            CardKind.CUSTOM -> {
                CustomPage(model)
            }

            is Card.Rule -> {
                RuleEditor(model, card.key)
            }

            CardKind.ZMANIM -> {
                ZmanimSettingsPage(
                    model.rememberHalachic().time,
                    OFFERED_SHITOS,
                    model.rememberShitos(),
                    onOpen = { model.pages.open(Card.Zman(it)) },
                    onShitos = model.settings::setShitos,
                    onResetList = model.settings::resetShitos,
                )
            }

            is Card.Zman -> {
                ZmanCard(model, card.key)
            }

            CardKind.WHERE -> {
                WhereChoices(model) {
                    model.locations.chooseDefaultPlace(it)
                    back()
                }
            }

            CardKind.PLACE_LOOKUP -> {
                PlaceLookupChoices(model)
            }

            CardKind.CALENDAR -> {
                CalendarChoices(model.rememberCalendarView(), model.settings::changeCalendarView)
            }

            CardKind.AUTO_SAVE -> {
                AutoSaveChoices(model)
            }

            CardKind.BEDIKOS -> {
                BedikosChoices(model, platform)
            }

            CardKind.KAVUA -> {
                KavuaChoices(model)
            }

            CardKind.RAV -> {
                RavQuestionsPage(model)
            }

            CardKind.NOTIFICATIONS -> {
                NotificationChoices(model, platform)
            }

            CardKind.SHABBOS -> {
                ShabbosChoices(model)
            }

            CardKind.DISCREET -> {
                DiscreetChoices(model)
            }

            CardKind.APP_LOCK -> {
                AppLockChoices(model, platform)
            }

            CardKind.BACKUP -> {
                BackupChoices(model, platform)
            }

            CardKind.SHARING -> {
                SharingPage(model)
            }

            CardKind.SHARE_AGREE -> {
                ShareAgreement(model, platform, onDone = back)
            }

            CardKind.SHARE_CODE -> {
                ShareCodePage(model, onCancel = back)
            }

            CardKind.SYNC_SERVER -> {
                SyncServerChoices(model, onDone = back)
            }

            CardKind.SYNC_EVERY -> {
                SyncEveryChoices(model, onDone = back)
            }

            CardKind.DELETED -> {
                RecentlyDeleted(model)
            }

            CardKind.HOW_TO -> {
                HowToList(model)
            }

            is Card.Topic -> {
                HowToPage(model, card.howTo)
            }

            CardKind.SOURCES -> {
                SourcesList(model)
            }

            is Card.Ruling -> {
                SourceCard(model, card.source)
            }

            CardKind.TERMS -> {
                TermsList()
            }

            CardKind.EXPORT -> {
                ExportChoices(model, platform)
            }

            CardKind.ABOUT -> {
                AboutCard(platform) { model.pages.open(CardKind.REPORT) }
            }

            CardKind.REPORT -> {
                ReportPage(
                    model.records.reportedApp,
                    reportTexts(model.records.reportedApp),
                    FullReport(model.records::report, platform::saveFile).takeIf { platform.canPickFiles },
                )
            }

            CardKind.ZMANIM_CITY -> {
                // Read once, so the way back does not come in as the page slides away after the first pick.
                val another = remember { model.zmanimPlace != null }
                WhereChoices(model, showsAnotherCity = another) {
                    model.showZmanimAt(it)
                    back()
                }
            }
        }
    }
}

/** What Report a problem says of 40seah. */
@Composable
private fun reportTexts(app: ReportedApp) =
    ReportTexts(
        stringResource(Res.string.report_mail_end),
        stringResource(Res.string.report_ai_end),
        reportPrompt(
            app,
            stringResource(Res.string.report_prompt_app),
            tag = "v0.1.3",
            stringResource(Res.string.report_prompt_end),
        ),
    )

@Composable
private fun AppModel.lookupName(lookup: PlaceLookup): String =
    locations.phone.phoneLookupName.takeIf { lookup == PlaceLookup.PHONE } ?: stringResource(Res.string.lookup_offline)

@Composable
private fun autoSaveText(seconds: Int): String =
    if (seconds <= 0) {
        stringResource(Res.string.auto_save_off)
    } else {
        stringResource(Res.string.auto_save_seconds, seconds.toString())
    }

/**
 * The Minhag card: the [MinhagChoices] and, under Custom, a row to its page, the only one with the rules. Under a named
 * preset it says where the rule searched for ([rule]) is changed, to her who can change it.
 */
@Composable
private fun MinhagCard(
    model: AppModel,
    rule: String? = null,
) {
    val custom = { model.pages.open(CardKind.CUSTOM) }
    val editable = model.rememberHalachic().isEditable
    if (rule != null && !editable && model.canEdit) {
        Note(stringResource(Res.string.minhag_rule_searched, stringResource(ruleTitle(rule))))
    }
    MinhagChoices(model, custom)
    if (editable) {
        Section(null) { ListRow(stringResource(Res.string.settings_custom), onClick = custom) }
    }
}

/**
 * The testing notice and the presets under their groups (ADR 0143), [onCustom] called once she picks Custom. A named
 * preset with other times, when she set some herself, first lists those it replaces and asks (ADR 0042).
 */
@Composable
fun MinhagChoices(
    model: AppModel,
    onCustom: () -> Unit = {},
) {
    TestingNotice()
    val settings = model.rememberHalachic()
    val replace =
        askFirst<PresetId>(
            stringResource(Res.string.minhag_times_title),
            stringResource(ShellRes.string.settings_replace),
            { preset ->
                listOf(stringResource(Res.string.minhag_times_text)) +
                    timeChanges(settings.time, Presets.of(preset).time)
            },
            onConfirm = model.settings::choosePreset,
        )
    PresetChoices(
        PresetId.entries,
        settings.preset,
        note = { preset ->
            stringResource(Res.string.custom_based_on, presetName(settings.base))
                .takeIf { preset == PresetId.CUSTOM && settings.isEditable }
        },
    ) { preset ->
        if (preset != PresetId.CUSTOM && settings.hasOwnTimes && timesDiffer(Presets.of(preset).time, settings.time)) {
            replace(preset)
        } else {
            model.settings.choosePreset(preset)
            if (preset == PresetId.CUSTOM && !model.refused) onCustom()
        }
    }
}

/** The [presets], each under its group's heading; Custom has none. */
@Composable
private fun PresetChoices(
    presets: List<PresetId>,
    selected: PresetId,
    note: @Composable (PresetId) -> String? = { null },
    onPick: (PresetId) -> Unit,
) = GroupedChoices(
    presets,
    selected,
    { presetName(it) },
    { preset -> preset.group?.let { stringResource(it.title) } },
    note,
    onPick,
)

/**
 * Custom's page: the named preset it starts from, then every rule under its topic, each opening its own card, and a
 * row that resets every rule and time to the base. Both ask first when she has changed anything.
 */
@Composable
private fun CustomPage(model: AppModel) {
    val settings = model.rememberHalachic()
    val restart =
        askFirst<PresetId>(
            stringResource(Res.string.custom_reset_title),
            stringResource(Res.string.custom_reset_confirm),
            { listOf(stringResource(Res.string.custom_reset_text, presetName(it))) },
            onConfirm = model.settings::startCustomFrom,
        )
    val changed = settings.editedFromBase()
    SectionTitle(stringResource(Res.string.custom_base))
    Note(stringResource(Res.string.custom_base_note))
    PresetChoices(PresetId.bases, settings.base) { base ->
        if (base != settings.base) {
            if (changed) restart(base) else model.settings.startCustomFrom(base)
        }
    }
    RuleSections(model, settings)
    ActionRow(stringResource(Res.string.custom_reset, presetName(settings.base))) { restart(settings.base) }
}

/**
 * Custom's rules, under each topic's heading, listed from the engine's rules so a new rule appears with no change
 * here; each opens its card.
 */
@Composable
private fun RuleSections(
    model: AppModel,
    settings: HalachicSettings,
) {
    Section(stringResource(Res.string.group_times)) {
        CalendarTimeRows(settings.time) { model.pages.open(Card.Zman(it)) }
    }
    // A rule this preset leaves to her rav, or that he answered, is changed only on the questions page (ADR 0087).
    SettingsCodec.rules.filter { !it.setByRav(settings) }.groupBy { it.group }.forEach { (group, rules) ->
        Section(stringResource(groupTitle(group))) { rules.forEach { RuleRow(model, settings, it, short = true) } }
    }
}

/**
 * A rule with its value in [settings], marked when her rav's answer set it; under Custom it opens the rule's card,
 * unless a question for her rav sets it. The Custom list, under its topics' headings, shows it [short].
 */
@Composable
internal fun RuleRow(
    model: AppModel,
    settings: HalachicSettings,
    rule: Rule,
    short: Boolean = false,
) = ListRow(
    stringResource(if (short) shortRuleTitle(rule.key) else ruleTitle(rule.key)),
    detail = ravChangedMark(rule.question, settings),
    value = stringResource(rule.value(settings).let { if (short) shortOptionLabel(it) else optionLabel(it) }),
    onClick = rule.ownCard(settings)?.let { { model.pages.open(it) } },
)

/** A line for each of the calendar's times that [to] changes from [from]: "Nightfall: 50 minutes instead of 72". */
@Composable
private fun timeChanges(
    from: TimeRules,
    to: TimeRules,
): List<String> =
    CalendarTime.entries.filter { it.stored(from) != it.stored(to) }.map { time ->
        stringResource(
            Res.string.minhag_times_line,
            stringResource(time.title),
            measureText(time.measure(to)),
            measureText(time.measure(from)),
        )
    }

/**
 * A card of the Zmanim settings page, with what a calendar time means here (`zman_<time>_note`). Changing one under
 * a named minhag first asks to make it Custom, starting from that minhag.
 */
@Composable
private fun ZmanCard(
    model: AppModel,
    key: String,
) {
    val settings = model.rememberHalachic()
    val makeCustom =
        askFirst<TimeRules>(
            stringResource(Res.string.zman_custom_title),
            stringResource(Res.string.zman_custom_confirm),
            { listOf(stringResource(Res.string.zman_custom_text, presetName(settings.preset))) },
            onConfirm = model.settings::setCalendarTimes,
        )
    ZmanimCard(
        key,
        settings.time,
        OFFERED_SHITOS,
        model.rememberShitos(),
        model.locations.place,
        model.now(),
        CalendarTime.of(key)?.let { stringResource(Res.allStringResources.named(it.key + ".note")) },
        onRules = if (settings.isEditable) model.settings::setCalendarTimes else makeCustom,
        onShitos = model.settings::setShitos,
    )
}

/** One rule's card, titled with its short name: its full name if that says more, its options, and its source. */
@Composable
private fun RuleEditor(
    model: AppModel,
    key: String,
) {
    val settings = model.rememberHalachic()
    val rule = SettingsCodec.rule(key)
    // The texts are compared, not their keys: a short name may repeat the full one in some languages.
    val name = stringResource(ruleTitle(key))
    if (name != stringResource(shortRuleTitle(key))) Note(name)
    Choices(rule.options, rule.value(settings), { stringResource(optionLabel(it)) }) { model.settings.setRule(key, it) }
    RuleSourceRow(model, key)
}

/**
 * The Vest kavua card: patterns to accept or ignore (never kept without a decision unless the rules say a simple
 * one sets by itself), then each vest kavua with its own onah beinonis switch.
 */
@Composable
private fun KavuaChoices(model: AppModel) {
    val state = remember(model.revision) { model.calendar.kavuahs() }
    val settings = model.rememberHalachic()
    val asksRav = RavLine.STEPPING_PATTERNS in settings.openForRav
    Note(stringResource(if (asksRav) Res.string.kavua_explain_ask_rav else Res.string.kavua_explain))
    val cancelsText =
        when (settings.vestos.besideKavua) {
            BesideKavua.STRAY_AND_BEINONIS_KEPT -> Res.string.kavua_cancels_beinonis_from_day_30
            BesideKavua.STRAY_KEPT, BesideKavua.KAVUA_ONLY -> Res.string.kavua_cancels_beinonis
        }
    if (state.suggestions.isEmpty() && state.kavuahs.isEmpty()) Note(stringResource(Res.string.kavua_none))
    if (state.suggestions.isNotEmpty()) {
        Section(stringResource(Res.string.kavua_suggested)) {
            state.suggestions.forEach { pattern ->
                RowFrame(kavuaText(pattern), trailing = {
                    Row {
                        QuietButton(stringResource(Res.string.kavua_accept), {
                            model.settings.decideKavua(pattern, KavuaChoice.ACCEPTED)
                        })
                        QuietButton(stringResource(Res.string.kavua_ignore), {
                            model.settings.decideKavua(pattern, KavuaChoice.IGNORED)
                        })
                    }
                })
            }
        }
    }
    // One that gave way to another vest kavua of the same days is shown as that one.
    state.kavuahs.filterNot { it.gaveWay }.forEachIndexed { i, kavua ->
        val pattern = kavua.pattern
        val uprooted = kavua.uprootedBy(state.now)
        val labels =
            listOfNotNull(
                stringResource(Res.string.option_lechumra).takeIf { pattern.lechumra },
                stringResource(Res.string.kavua_automatic).takeIf { kavua.automatic && !pattern.lechumra },
                stringResource(Res.string.kavua_in_doubt).takeIf { kavua.inDoubt && !uprooted },
                stringResource(Res.string.kavua_uprooted).takeIf { uprooted },
            )
        // One card for each vest kavua in effect: what it is, its onah beinonis switch, and Stop; one kept
        // lechumra has neither, as it cancels nothing and is kept whatever she decides.
        Section(stringResource(Res.string.kavua_in_effect).takeIf { i == 0 }) {
            ListRow(kavuaText(pattern), detail = dateLineOrNull(labels))
            if (!pattern.lechumra) {
                if (!uprooted) {
                    ToggleRow(
                        stringResource(cancelsText),
                        kavua.cancelsOnahBeinonis,
                        { model.settings.decideKavua(pattern, KavuaChoice.ACCEPTED, it) },
                    )
                }
                ListRow(
                    stringResource(Res.string.kavua_stop),
                    onClick = { model.settings.decideKavua(pattern, KavuaChoice.IGNORED) },
                    opens = false,
                )
            }
        }
    }
}

/** The place lookup card: the city list in the app, or the phone's own lookup. */
@Composable
private fun PlaceLookupChoices(model: AppModel) {
    Choices(
        listOfNotNull(PlaceLookup.OFFLINE, PlaceLookup.PHONE.takeIf { model.locations.phone.phoneLookupName != null }),
        model.locations.placeLookup,
        { model.lookupName(it) },
        note = {
            stringResource(
                when (it) {
                    PlaceLookup.PHONE -> Res.string.lookup_phone_note
                    else -> Res.string.lookup_offline_note
                },
            )
        },
        onPick = { model.locations.placeLookup = it },
    )
}

/** The auto-save card: the countdown before a new entry saves itself, or off. */
@Composable
private fun AutoSaveChoices(model: AppModel) {
    val current = remember(model.revision) { model.settings.autoSaveSeconds() }
    Note(stringResource(Res.string.auto_save_explain))
    Choices(AutoSave.CHOICES_SECONDS, current, { autoSaveText(it) }, onPick = model.settings::setAutoSaveSeconds)
}
