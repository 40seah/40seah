package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.ActionRow
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PageTitle
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.RowFrame
import app.fortyseah.design.parts.SearchField
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.SwitchCard
import app.fortyseah.design.parts.ToggleRow
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.design.text.APP_LANGUAGES
import app.fortyseah.design.text.named
import app.fortyseah.design.text.onOff
import app.fortyseah.diagnostics.AdvancedSection
import app.fortyseah.diagnostics.ReportPage
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.places.PlaceLookup
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.REPOSITORY
import app.fortyseah.ui.extras.AboutChoices
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.editedFromBase
import app.fortyseah.ui.model.ownCard
import app.fortyseah.ui.model.setByRav
import app.fortyseah.ui.model.timesDiffer
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.rememberFlag
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.rememberNotificationPrefs
import app.fortyseah.ui.rememberShitos
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.res.auto_save_explain
import app.fortyseah.ui.res.auto_save_off
import app.fortyseah.ui.res.auto_save_seconds
import app.fortyseah.ui.res.calendar_civil
import app.fortyseah.ui.res.calendar_hebrew
import app.fortyseah.ui.res.calendar_other_dates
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
import app.fortyseah.ui.res.kavua_explain
import app.fortyseah.ui.res.kavua_ignore
import app.fortyseah.ui.res.kavua_in_doubt
import app.fortyseah.ui.res.kavua_in_effect
import app.fortyseah.ui.res.kavua_none
import app.fortyseah.ui.res.kavua_stop
import app.fortyseah.ui.res.kavua_suggested
import app.fortyseah.ui.res.kavua_uprooted
import app.fortyseah.ui.res.lang_en
import app.fortyseah.ui.res.lang_he
import app.fortyseah.ui.res.lang_yi
import app.fortyseah.ui.res.language_system
import app.fortyseah.ui.res.lookup_offline
import app.fortyseah.ui.res.lookup_offline_note
import app.fortyseah.ui.res.lookup_phone_note
import app.fortyseah.ui.res.minhag_rule_searched
import app.fortyseah.ui.res.minhag_times_confirm
import app.fortyseah.ui.res.minhag_times_line
import app.fortyseah.ui.res.minhag_times_text
import app.fortyseah.ui.res.minhag_times_title
import app.fortyseah.ui.res.option_lechumra
import app.fortyseah.ui.res.past_count
import app.fortyseah.ui.res.report_prompt
import app.fortyseah.ui.res.section_general
import app.fortyseah.ui.res.section_halacha
import app.fortyseah.ui.res.section_help
import app.fortyseah.ui.res.section_places
import app.fortyseah.ui.res.section_privacy
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_kavua_to_review
import app.fortyseah.ui.res.settings_search
import app.fortyseah.ui.res.tab_settings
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
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.PhoneLocator
import app.fortyseah.zmanim.ui.text.measureText
import app.fortyseah.zmanim.ui.zmanimCardTitle
import org.jetbrains.compose.resources.stringResource

/** The Settings tab: one row per setting, each opening its own card. */
@Composable
fun SettingsScreen(
    model: AppModel,
    platform: Platform,
    modifier: Modifier = Modifier,
) {
    val revision = model.revision
    Column(
        modifier
            .scrollingPage(),
    ) {
        PageTitle(stringResource(Res.string.tab_settings))
        var query by rememberSaveable { mutableStateOf("") }
        SearchField(query, stringResource(Res.string.settings_search)) { query = it }
        val found = model.settingsFound(query)
        if (found != null) return@Column FoundSettings(found, model::open)
        val open = { kind: CardKind -> { model.open(Card(kind)) } }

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
            val hebrew = model.rememberFlag(Flag.HEBREW_CALENDAR)
            Opens(CardKind.CALENDAR, calendarName(hebrew))
            Opens(CardKind.AUTO_SAVE, autoSaveText(model.autoSaveSeconds()))
            Opens(CardKind.BEDIKOS, onOff(!model.rememberHalachic().bedikos.keepsNone))
        }
        Section(stringResource(Res.string.section_halacha)) {
            PresetRow(model, open(CardKind.MINHAG))
            Opens(CardKind.ZMANIM)
            val review = remember(revision) { model.kavuahs().suggestions.size }
            Opens(
                CardKind.KAVUA,
                stringResource(Res.string.settings_kavua_to_review, review.toString()).takeIf { review > 0 },
            )
            val asks = remember(revision) { model.ravQuestions().size }
            Opens(CardKind.RAV, asks.toString().takeIf { asks > 0 })
            PastPeriodsRow(model, open(CardKind.PAST_PERIODS))
        }
        Section(stringResource(Res.string.section_places)) {
            LocationRow(model, open(CardKind.WHERE))
            Opens(CardKind.PLACE_LOOKUP, lookupName(model.locations.placeLookup, platform))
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
        Section(stringResource(Res.string.section_help)) {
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
) = ListRow(cardTitle(Card(kind)), icon = kind.icon, detail = detail, value = value, onClick = onClick)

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
    stringResource(Res.string.past_count, remember(model.revision) { model.sightingCount() }.toString()),
    onClick = onClick,
)

/** A card's title: its own, or the rule's or topic's it opens. */
@Composable
fun cardTitle(card: Card): String =
    when (card.kind) {
        CardKind.RULE -> {
            stringResource(shortRuleTitle(card.key.orEmpty()))
        }

        CardKind.SOURCE -> {
            card.source?.let { stringResource(it.title) }.orEmpty()
        }

        CardKind.HOW_TO_PAGE -> {
            card.howTo?.let { stringResource(it.title) }.orEmpty()
        }

        CardKind.ZMAN -> {
            zmanimCardTitle(card.key.orEmpty())?.let { stringResource(it) }.orEmpty()
        }

        else -> {
            card.kind.title
                ?.let { stringResource(it) }
                .orEmpty()
        }
    }

/** The card on top, drawn over the tabs. */
@Composable
fun SettingCard(
    card: Card,
    model: AppModel,
    platform: Platform,
) {
    val back = { model.closeCard(card) }
    // Past periods has its own Save button, an entry's place its own title, the tour its steps: each draws its page.
    if (card.kind == CardKind.PAST_PERIODS) return PastPeriodsCard(model, onBack = back, onDone = back)
    if (card.kind == CardKind.ENTRY_PLACE) return EntryPlacePage(model, onBack = back)
    if (card.kind == CardKind.TOUR) return Tour(model, onClose = back)
    CardPage(cardTitle(card), back) {
        when (card.kind) {
            CardKind.LANGUAGE -> {
                LanguageChoices(platform)
            }

            CardKind.MINHAG -> {
                MinhagCard(model, card.key)
            }

            CardKind.CUSTOM -> {
                CustomPage(model)
            }

            CardKind.RULE -> {
                card.key?.let { RuleEditor(model, it) }
            }

            CardKind.ZMANIM -> {
                ZmanimSettingsPage(
                    model.rememberHalachic().time,
                    model.rememberShitos(),
                    onOpen = { model.open(Card(CardKind.ZMAN, it)) },
                    onShitos = model::setShitos,
                    onResetList = model::resetShitos,
                )
            }

            CardKind.ZMAN -> {
                card.key?.let { ZmanCard(model, it) }
            }

            CardKind.WHERE -> {
                WhereChoices(model) {
                    model.locations.chooseDefaultPlace(it)
                    back()
                }
            }

            CardKind.PLACE_LOOKUP -> {
                PlaceLookupChoices(model, platform)
            }

            CardKind.CALENDAR -> {
                CalendarChoices(model)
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

            CardKind.HOW_TO_PAGE -> {
                card.howTo?.let { HowToPage(model, it) }
            }

            CardKind.SOURCES -> {
                SourcesList(model)
            }

            CardKind.SOURCE -> {
                card.source?.let { SourceCard(model, it) }
            }

            CardKind.TERMS -> {
                TermsList()
            }

            CardKind.EXPORT -> {
                ExportChoices(model, platform)
            }

            CardKind.ABOUT -> {
                AboutChoices(platform) { model.open(Card(CardKind.REPORT)) }
            }

            CardKind.REPORT -> {
                ReportPage(
                    model.reportedApp,
                    stringResource(Res.string.report_prompt, REPOSITORY),
                    platform.canPickFiles,
                    model::report,
                    platform::saveFile,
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

/** The app's languages, each named in itself; null is the phone's own. */
private val LANGUAGES =
    listOf(null to Res.string.language_system) +
        APP_LANGUAGES.zip(listOf(Res.string.lang_en, Res.string.lang_he, Res.string.lang_yi))

@Composable
fun languageName(tag: String?): String =
    stringResource(LANGUAGES.firstOrNull { it.first == tag }?.second ?: Res.string.language_system)

@Composable
private fun calendarName(hebrew: Boolean): String =
    stringResource(if (hebrew) Res.string.calendar_hebrew else Res.string.calendar_civil)

@Composable
private fun lookupName(
    lookup: PlaceLookup,
    platform: PhoneLocator,
): String = platform.phoneLookupName.takeIf { lookup == PlaceLookup.PHONE } ?: stringResource(Res.string.lookup_offline)

@Composable
private fun autoSaveText(seconds: Int): String =
    if (seconds <= 0) {
        stringResource(Res.string.auto_save_off)
    } else {
        stringResource(Res.string.auto_save_seconds, seconds.toString())
    }

/** The language card: the phone's language, or English, Hebrew or Yiddish, each named in itself. */
@Composable
fun LanguageChoices(platform: PhoneLanguage) {
    Choices(LANGUAGES.map { it.first }, platform.language, { languageName(it) }, onPick = platform::chooseLanguage)
}

/**
 * The Minhag card: the [MinhagChoices] and, under Custom, a row to its page, the only one with the rules. Under a named
 * preset it says where the rule searched for ([rule]) is changed, to her who can change it.
 */
@Composable
private fun MinhagCard(
    model: AppModel,
    rule: String?,
) {
    val custom = { model.open(Card(CardKind.CUSTOM)) }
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
 * The testing notice and the presets offered (ADR 0048), [onCustom] called once she picks Custom. A named preset with
 * other times first lists the times it replaces and asks (ADR 0042).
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
            stringResource(Res.string.minhag_times_confirm),
            { preset ->
                listOf(stringResource(Res.string.minhag_times_text, presetName(preset))) +
                    timeChanges(settings.time, Presets.of(preset).time)
            },
            onConfirm = model::choosePreset,
        )
    Choices(
        PresetId.choices(PresetId.entries, settings.preset),
        settings.preset,
        { presetName(it) },
        note = { preset ->
            stringResource(Res.string.custom_based_on, presetName(settings.base))
                .takeIf { preset == PresetId.CUSTOM && settings.isEditable }
        },
    ) { preset ->
        if (preset != PresetId.CUSTOM && timesDiffer(Presets.of(preset).time, settings.time)) {
            replace(preset)
        } else {
            model.choosePreset(preset)
            if (preset == PresetId.CUSTOM && !model.refused) onCustom()
        }
    }
}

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
            onConfirm = model::startCustomFrom,
        )
    val changed = settings.editedFromBase()
    Choices(
        PresetId.choices(PresetId.bases, settings.base),
        settings.base,
        { presetName(it) },
        title = stringResource(Res.string.custom_base),
        onPick = { base ->
            if (base != settings.base) {
                if (changed) restart(base) else model.startCustomFrom(base)
            }
        },
    )
    Note(stringResource(Res.string.custom_base_note))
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
        CalendarTimeRows(settings.time) { model.open(Card(CardKind.ZMAN, it)) }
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
    onClick = rule.ownCard(settings)?.let { { model.open(it) } },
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
            onConfirm = model::setCalendarTimes,
        )
    ZmanimCard(
        key,
        settings.time,
        model.rememberShitos(),
        model.locations.place,
        model.now(),
        CalendarTime.of(key)?.let { stringResource(Res.allStringResources.named(it.key + ".note")) },
        onRules = if (settings.isEditable) model::setCalendarTimes else makeCustom,
        onShitos = model::setShitos,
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
    Choices(rule.options, rule.value(settings), { stringResource(optionLabel(it)) }) { model.setRule(key, it) }
    RuleSourceRow(model, key)
}

/**
 * The Vest kavua card: patterns to accept or ignore (never kept without a decision unless the rules say a simple
 * one sets by itself), then each vest kavua with its own onah beinonis switch.
 */
@Composable
private fun KavuaChoices(model: AppModel) {
    val state = remember(model.revision) { model.kavuahs() }
    Note(stringResource(Res.string.kavua_explain))
    if (state.suggestions.isEmpty() && state.kavuahs.isEmpty()) Note(stringResource(Res.string.kavua_none))
    if (state.suggestions.isNotEmpty()) {
        Section(stringResource(Res.string.kavua_suggested)) {
            state.suggestions.forEach { pattern ->
                RowFrame(kavuaText(pattern), trailing = {
                    Row {
                        QuietButton(stringResource(Res.string.kavua_accept), {
                            model.decideKavua(pattern, KavuaChoice.ACCEPTED)
                        })
                        QuietButton(stringResource(Res.string.kavua_ignore), {
                            model.decideKavua(pattern, KavuaChoice.IGNORED)
                        })
                    }
                })
            }
        }
    }
    // One kept lechumra that gave way to the same vest kavua in full is shown as that one.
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
        // One card for each vest kavua in effect: what it is, its onah beinonis switch, and Stop; one kept lechumra
        // until the rav answers has neither, as it cancels nothing and is kept whatever she decides.
        Section(stringResource(Res.string.kavua_in_effect).takeIf { i == 0 }) {
            ListRow(kavuaText(pattern), detail = labels.joinToString(" · ").ifEmpty { null })
            if (!pattern.lechumra) {
                if (!uprooted) {
                    ToggleRow(
                        stringResource(Res.string.kavua_cancels_beinonis),
                        kavua.cancelsOnahBeinonis,
                        { model.decideKavua(pattern, KavuaChoice.ACCEPTED, it) },
                    )
                }
                ListRow(
                    stringResource(Res.string.kavua_stop),
                    onClick = { model.decideKavua(pattern, KavuaChoice.IGNORED) },
                    opens = false,
                )
            }
        }
    }
}

/** The place lookup card: the city list in the app, or the phone's own lookup. */
@Composable
private fun PlaceLookupChoices(
    model: AppModel,
    platform: PhoneLocator,
) {
    val lookup = model.locations.placeLookup
    Choices(
        listOfNotNull(PlaceLookup.OFFLINE, PlaceLookup.PHONE.takeIf { platform.phoneLookupName != null }),
        lookup,
        { lookupName(it, platform) },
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
    val current = remember(model.revision) { model.autoSaveSeconds() }
    Note(stringResource(Res.string.auto_save_explain))
    Choices(AutoSave.CHOICES_SECONDS, current, { autoSaveText(it) }, onPick = model::setAutoSaveSeconds)
}

/** The Calendar card: civil or Hebrew months, and whether each square also shows the other calendar's date. */
@Composable
private fun CalendarChoices(model: AppModel) {
    val hebrew = model.rememberFlag(Flag.HEBREW_CALENDAR)
    val other = model.rememberFlag(Flag.OTHER_DATES)
    Choices(listOf(false, true), hebrew, { calendarName(it) }, onPick = { model.setFlag(Flag.HEBREW_CALENDAR, it) })
    SwitchCard(stringResource(Res.string.calendar_other_dates), other, { model.setFlag(Flag.OTHER_DATES, it) })
}
