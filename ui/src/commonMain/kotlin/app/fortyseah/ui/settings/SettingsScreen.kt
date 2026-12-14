package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.engine.place.PlaceLookup
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.ZmanimTable
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Flag
import app.fortyseah.ui.Platform
import app.fortyseah.ui.extras.AboutChoices
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.parts.CardPage
import app.fortyseah.ui.parts.Choices
import app.fortyseah.ui.parts.ConfirmDialog
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.PageTitle
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.SwitchCard
import app.fortyseah.ui.parts.ToggleRow
import app.fortyseah.ui.parts.scrollingPage
import app.fortyseah.ui.place.PlaceSearch
import app.fortyseah.ui.place.placeName
import app.fortyseah.ui.rememberFlag
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.auto_save_explain
import app.fortyseah.ui.res.auto_save_off
import app.fortyseah.ui.res.auto_save_seconds
import app.fortyseah.ui.res.bedikos_explain
import app.fortyseah.ui.res.bedikos_on_today
import app.fortyseah.ui.res.calendar_civil
import app.fortyseah.ui.res.calendar_hebrew
import app.fortyseah.ui.res.calendar_other_dates
import app.fortyseah.ui.res.custom_base
import app.fortyseah.ui.res.custom_base_note
import app.fortyseah.ui.res.custom_based_on
import app.fortyseah.ui.res.custom_locked
import app.fortyseah.ui.res.custom_reset
import app.fortyseah.ui.res.custom_reset_confirm
import app.fortyseah.ui.res.custom_reset_text
import app.fortyseah.ui.res.custom_reset_title
import app.fortyseah.ui.res.group_times
import app.fortyseah.ui.res.home_explain
import app.fortyseah.ui.res.home_none
import app.fortyseah.ui.res.home_remove
import app.fortyseah.ui.res.kavua_accept
import app.fortyseah.ui.res.kavua_automatic
import app.fortyseah.ui.res.kavua_cancels_beinonis
import app.fortyseah.ui.res.kavua_explain
import app.fortyseah.ui.res.kavua_ignore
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
import app.fortyseah.ui.res.minhag_times_confirm
import app.fortyseah.ui.res.minhag_times_line
import app.fortyseah.ui.res.minhag_times_text
import app.fortyseah.ui.res.minhag_times_title
import app.fortyseah.ui.res.past_count
import app.fortyseah.ui.res.section_general
import app.fortyseah.ui.res.section_halacha
import app.fortyseah.ui.res.section_help
import app.fortyseah.ui.res.section_places
import app.fortyseah.ui.res.section_privacy
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_kavua_to_review
import app.fortyseah.ui.res.tab_settings
import app.fortyseah.ui.res.zman_custom_confirm
import app.fortyseah.ui.res.zman_custom_text
import app.fortyseah.ui.res.zman_custom_title
import app.fortyseah.ui.res.zman_note_candle_lighting
import app.fortyseah.ui.res.zman_note_nightfall
import app.fortyseah.ui.res.zmanim_calendar_uses
import app.fortyseah.ui.text.kavuaText
import app.fortyseah.ui.text.onOff
import app.fortyseah.ui.zmanim.CalendarTimeRows
import app.fortyseah.ui.zmanim.ZmanimCard
import app.fortyseah.ui.zmanim.ZmanimSettingsPage
import app.fortyseah.ui.zmanim.calendarTimeValues
import app.fortyseah.ui.zmanim.zmanimCardTitle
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
        val open = { kind: CardKind -> { model.open(Card(kind)) } }

        @Composable
        fun Opens(
            kind: CardKind,
            value: String? = null,
            detail: String? = null,
        ) = CardRow(kind, value, detail, open(kind))

        Section(stringResource(Res.string.section_general)) {
            LanguageRow(platform, open(CardKind.LANGUAGE))
            val hebrew = model.rememberFlag(Flag.HEBREW_CALENDAR)
            Opens(CardKind.CALENDAR, calendarName(hebrew))
            Opens(CardKind.AUTO_SAVE, autoSaveText(model.autoSaveSeconds()))
            Opens(CardKind.BEDIKOS, onOff(model.rememberFlag(Flag.BEDIKAH_TICKS)))
        }
        Section(stringResource(Res.string.section_halacha)) {
            PresetRow(model, open(CardKind.MINHAG))
            Opens(CardKind.ZMANIM)
            val review = remember(revision) { model.kavuahs().suggestions.size }
            Opens(
                CardKind.KAVUA,
                stringResource(Res.string.settings_kavua_to_review, review.toString()).takeIf { review > 0 },
            )
            PastPeriodsRow(model, open(CardKind.PAST_PERIODS))
        }
        Section(stringResource(Res.string.section_places)) {
            HomeRow(model, open(CardKind.HOME))
            Opens(CardKind.PLACE_LOOKUP, lookupName(model.placeLookup(), platform))
        }
        Section(stringResource(Res.string.section_reminders)) {
            val prefs = remember(revision) { model.notificationPrefs() }
            Opens(CardKind.NOTIFICATIONS)
            Opens(CardKind.SHABBOS, onOff(prefs.on(ReminderKind.REST_STATUS)))
            Opens(CardKind.DISCREET, onOff(prefs.discreet))
        }
        Section(stringResource(Res.string.section_privacy)) {
            Opens(CardKind.APP_LOCK, onOff(model.rememberFlag(Flag.APP_LOCK)))
            if (platform.backupName != null) {
                // While backup is on, the row says when it last ran; otherwise On or Off.
                val record = remember(revision) { platform.backupRecord() }
                Opens(CardKind.BACKUP, onOff(record != null), record?.let { backupLastText(it, short = true) })
            }
            if (model.canExport()) Opens(CardKind.EXPORT)
            Opens(CardKind.DELETED)
        }
        Section(stringResource(Res.string.section_help)) { Opens(CardKind.SOURCES) }
        Section(null) { Opens(CardKind.ABOUT, platform.appVersion) }
    }
}

/** A row that opens a card, with the card's title and icon; without [onClick] it only shows, as on the first run. */
@Composable
private fun CardRow(
    kind: CardKind,
    value: String? = null,
    detail: String? = null,
    onClick: (() -> Unit)?,
) = ListRow(cardTitle(Card(kind)), icon = kind.icon, detail = detail, value = value, onClick = onClick)

/** The Language row, shown only where the app can choose its own language; [onClick] opens it. */
@Composable
fun LanguageRow(
    platform: Platform,
    onClick: () -> Unit,
) {
    if (platform.canChooseLanguage) CardRow(CardKind.LANGUAGE, languageName(platform.language), onClick = onClick)
}

/** The Home location row; [onClick] opens it. */
@Composable
fun HomeRow(
    model: AppModel,
    onClick: () -> Unit,
) = CardRow(
    CardKind.HOME,
    remember(model.revision) { model.homePlace() }?.let { placeName(it) } ?: stringResource(Res.string.home_none),
    onClick = onClick,
)

/** The rules row, naming the preset; without [onClick] it only shows, as on the first run. */
@Composable
fun PresetRow(
    model: AppModel,
    onClick: (() -> Unit)?,
) {
    val preset = remember(model.revision) { model.halachic() }.preset
    CardRow(CardKind.MINHAG, presetName(preset), onClick = onClick)
}

/** The Past periods row, with how many are saved; [onClick] opens it. */
@Composable
fun PastPeriodsRow(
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
            stringResource(ruleTitle(card.rule.orEmpty()))
        }

        CardKind.SOURCE -> {
            card.source?.let { stringResource(it.title) }.orEmpty()
        }

        CardKind.ZMAN -> {
            stringResource(zmanimCardTitle(card.rule.orEmpty()))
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
    val back = model::closeCard
    // Past periods has its own Save button, so it draws its own page.
    if (card.kind == CardKind.PAST_PERIODS) return PastPeriodsCard(model, onBack = back, onDone = back)
    CardPage(cardTitle(card), back) {
        when (card.kind) {
            CardKind.LANGUAGE -> {
                LanguageChoices(platform)
            }

            CardKind.MINHAG -> {
                MinhagCard(model)
            }

            CardKind.CUSTOM -> {
                CustomPage(model)
            }

            CardKind.RULE -> {
                card.rule?.let { RuleEditor(model, it) }
            }

            CardKind.ZMANIM -> {
                ZmanimSettingsPage(
                    remember(model.revision) { model.halachic() }.time,
                    remember(model.revision) { model.shitos() },
                    stringResource(Res.string.zmanim_calendar_uses),
                    onOpen = { model.open(Card(CardKind.ZMAN, it)) },
                    onShitos = model::setShitos,
                    onResetList = model::resetShitos,
                )
            }

            CardKind.ZMAN -> {
                card.rule?.let { ZmanCard(model, it) }
            }

            CardKind.HOME -> {
                HomeChoices(model, platform, onDone = back)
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
                BedikosChoices(model)
            }

            CardKind.KAVUA -> {
                KavuaChoices(model)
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

            CardKind.DELETED -> {
                RecentlyDeleted(model)
            }

            CardKind.SOURCES -> {
                SourcesList(model)
            }

            CardKind.SOURCE -> {
                card.source?.let { SourceCard(it) }
            }

            CardKind.EXPORT -> {
                ExportChoices(model, platform)
            }

            CardKind.ABOUT -> {
                AboutChoices(platform)
            }

            CardKind.ZMANIM_CITY -> {
                PlaceSearch(
                    search = model::search,
                    currentPlace = null,
                    canRequestLocation = false,
                    onRequestLocation = {},
                    onPick = {
                        model.zmanimPlace = it
                        back()
                    },
                )
            }
        }
    }
}

/** The app's languages, each named in itself; null is the phone's own. */
private val LANGUAGES =
    listOf(
        null to Res.string.language_system,
        "en" to Res.string.lang_en,
        "he" to Res.string.lang_he,
        "yi" to Res.string.lang_yi,
    )

@Composable
fun languageName(tag: String?): String =
    stringResource(LANGUAGES.firstOrNull { it.first == tag }?.second ?: Res.string.language_system)

@Composable
private fun calendarName(hebrew: Boolean): String =
    stringResource(if (hebrew) Res.string.calendar_hebrew else Res.string.calendar_civil)

@Composable
private fun lookupName(
    lookup: PlaceLookup,
    platform: Platform,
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
fun LanguageChoices(platform: Platform) {
    Choices(LANGUAGES.map { it.first }, platform.language, { languageName(it) }, onPick = platform::chooseLanguage)
}

/**
 * The Minhag card: every preset, then the values of the one in use. Picking Custom opens its own page; a named preset's
 * values are shown but cannot be changed.
 */
@Composable
private fun MinhagCard(model: AppModel) {
    val settings = remember(model.revision) { model.halachic() }
    val custom = { model.open(Card(CardKind.CUSTOM)) }
    var replacing by remember { mutableStateOf<PresetId?>(null) }
    Choices(
        PresetId.entries,
        settings.preset,
        { presetName(it) },
        note = { preset ->
            stringResource(Res.string.custom_based_on, presetName(settings.base))
                .takeIf { preset == PresetId.CUSTOM && settings.isEditable }
        },
    ) { preset ->
        // A named minhag brings its own times: she first sees which of hers it replaces.
        if (preset != PresetId.CUSTOM && Presets.of(preset).time != settings.time) {
            replacing = preset
        } else {
            model.choosePreset(preset)
            if (preset == PresetId.CUSTOM) custom()
        }
    }
    replacing?.let { preset ->
        val name = presetName(preset)
        ConfirmDialog(
            stringResource(Res.string.minhag_times_title),
            (
                listOf(stringResource(Res.string.minhag_times_text, name)) +
                    timeChanges(settings.time, Presets.of(preset).time)
            ).joinToString("\n"),
            stringResource(Res.string.minhag_times_confirm),
        ) { replace ->
            replacing = null
            if (replace) model.choosePreset(preset)
        }
    }
    if (settings.isEditable) {
        Section(null) { ListRow(stringResource(Res.string.settings_custom), onClick = custom) }
    } else {
        Note(stringResource(Res.string.custom_locked))
        RuleSections(model, settings)
    }
}

/**
 * Custom's page: the named preset it starts from, then every rule under its topic, each opening its own card, and a
 * row that resets every rule to the base, after a confirmation.
 */
@Composable
private fun CustomPage(model: AppModel) {
    val settings = remember(model.revision) { model.halachic() }
    Choices(
        PresetId.bases,
        settings.base,
        { presetName(it) },
        title = stringResource(Res.string.custom_base),
        onPick = model::startCustomFrom,
    )
    Note(stringResource(Res.string.custom_base_note))
    RuleSections(model, settings)
    var confirming by remember { mutableStateOf(false) }
    val base = presetName(settings.base)
    Section(null) {
        ListRow(stringResource(Res.string.custom_reset, base), onClick = { confirming = true }, opens = false)
    }
    if (confirming) {
        ConfirmDialog(
            stringResource(Res.string.custom_reset_title),
            stringResource(Res.string.custom_reset_text, base),
            stringResource(Res.string.custom_reset_confirm),
        ) { reset ->
            confirming = false
            if (reset) model.resetCustom()
        }
    }
}

/**
 * Every rule, under its topic's heading, listed from the engine's rules so a new rule appears with no change
 * here. Every value can be seen; only Custom opens a rule to change it.
 */
@Composable
private fun RuleSections(
    model: AppModel,
    settings: HalachicSettings,
) {
    Section(stringResource(Res.string.group_times)) {
        CalendarTimeRows(settings.time, if (settings.isEditable) ({ model.open(Card(CardKind.ZMAN, it)) }) else null)
    }
    SettingsCodec.rules.groupBy { it.group }.forEach { (group, rules) ->
        Section(stringResource(groupTitle(group))) {
            rules.forEach { rule ->
                ListRow(
                    stringResource(ruleTitle(rule.key)),
                    value = stringResource(optionLabel(rule.value(settings))),
                    onClick = if (settings.isEditable) ({ model.open(Card(CardKind.RULE, rule.key)) }) else null,
                )
            }
        }
    }
}

/** A line for each of the calendar's times that [to] changes from [from]: "Nightfall: 50 minutes instead of 72". */
@Composable
private fun timeChanges(
    from: TimeRules,
    to: TimeRules,
): List<String> {
    val was = calendarTimeValues(from)
    return calendarTimeValues(to)
        .filter { (key, now) -> was[key] != now }
        .map { (key, now) ->
            stringResource(Res.string.minhag_times_line, stringResource(zmanimCardTitle(key)), now, was.getValue(key))
        }
}

/**
 * A card of the Zmanim settings page, with what its time means here. Changing a calendar time under a named minhag
 * first asks to make it Custom, starting from that minhag.
 */
@Composable
private fun ZmanCard(
    model: AppModel,
    key: String,
) {
    val settings = remember(model.revision) { model.halachic() }
    var asking by remember { mutableStateOf<TimeRules?>(null) }
    val note =
        when (key) {
            ZmanimTable.NIGHTFALL -> Res.string.zman_note_nightfall
            ZmanimTable.CANDLE_LIGHTING -> Res.string.zman_note_candle_lighting
            else -> null
        }
    ZmanimCard(
        key,
        settings.time,
        remember(model.revision) { model.shitos() },
        remember(model.revision) { model.place() },
        model.now(),
        note?.let { stringResource(it) },
        onRules = { if (settings.isEditable) model.setCalendarTimes(it) else asking = it },
        onShitos = model::setShitos,
    )
    asking?.let { rules ->
        ConfirmDialog(
            stringResource(Res.string.zman_custom_title),
            stringResource(Res.string.zman_custom_text, presetName(settings.preset)),
            stringResource(Res.string.zman_custom_confirm),
        ) { change ->
            asking = null
            if (change) model.setCalendarTimes(rules)
        }
    }
}

/** One rule's card: its options, each saved at once, and its source. */
@Composable
private fun RuleEditor(
    model: AppModel,
    key: String,
) {
    val settings = remember(model.revision) { model.halachic() }
    val rule = SettingsCodec.rule(key)
    Choices(rule.options, rule.value(settings), { stringResource(optionLabel(it)) }) { model.setRule(key, it) }
    RuleSourceRow(model, key)
}

/**
 * The Veses kavua card: patterns to accept or ignore (never kept without a decision unless the rules say a simple
 * one sets by itself), then each veses kavua with its own onah beinonis switch.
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
    state.kavuahs.forEachIndexed { i, kavua ->
        val pattern = kavua.pattern
        val uprooted = kavua.uprootedBy(state.now)
        val labels =
            listOfNotNull(
                stringResource(Res.string.kavua_automatic).takeIf { kavua.automatic },
                stringResource(Res.string.kavua_uprooted).takeIf { uprooted },
            )
        // One card for each veses kavua in effect: what it is, its onah beinonis switch, and Stop.
        Section(stringResource(Res.string.kavua_in_effect).takeIf { i == 0 }) {
            ListRow(kavuaText(pattern), detail = labels.joinToString(" · ").ifEmpty { null })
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

/** The home location card: the place now set, and search to change it. */
@Composable
fun HomeChoices(
    model: AppModel,
    platform: Platform,
    onDone: () -> Unit,
) {
    val home = remember(model.revision) { model.homePlace() }
    Note(stringResource(Res.string.home_explain))
    if (home != null) {
        Section(null) {
            RowFrame(placeName(home), trailing = {
                QuietButton(stringResource(Res.string.home_remove), { model.setHomePlace(null) })
            })
        }
    }
    PlaceSearch(
        search = model::search,
        currentPlace = model.currentPlace,
        canRequestLocation = platform.canRequestLocation,
        onRequestLocation = platform::requestLocation,
        onPick = {
            model.setHomePlace(it)
            onDone()
        },
    )
}

/** The place lookup card: the city list in the app, or the phone's own lookup. */
@Composable
fun PlaceLookupChoices(
    model: AppModel,
    platform: Platform,
) {
    val lookup = remember(model.revision) { model.placeLookup() }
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
        onPick = model::setPlaceLookup,
    )
}

/** The auto-save card: the countdown before a new entry saves itself, or off. */
@Composable
private fun AutoSaveChoices(model: AppModel) {
    val current = remember(model.revision) { model.autoSaveSeconds() }
    Note(stringResource(Res.string.auto_save_explain))
    Choices(AutoSave.CHOICES_SECONDS, current, { autoSaveText(it) }, onPick = model::setAutoSaveSeconds)
}

/** The Bedikos card: whether the day's bedikos show on Today to check off. They are a personal record. */
@Composable
private fun BedikosChoices(model: AppModel) {
    Note(stringResource(Res.string.bedikos_explain))
    SwitchCard(
        stringResource(Res.string.bedikos_on_today),
        model.rememberFlag(Flag.BEDIKAH_TICKS),
        { model.setFlag(Flag.BEDIKAH_TICKS, it) },
    )
}

/** The Calendar card: civil or Hebrew months, and whether each square also shows the other calendar's date. */
@Composable
private fun CalendarChoices(model: AppModel) {
    val hebrew = model.rememberFlag(Flag.HEBREW_CALENDAR)
    val other = model.rememberFlag(Flag.OTHER_DATES)
    Choices(listOf(false, true), hebrew, { calendarName(it) }, onPick = { model.setFlag(Flag.HEBREW_CALENDAR, it) })
    SwitchCard(stringResource(Res.string.calendar_other_dates), other, { model.setFlag(Flag.OTHER_DATES, it) })
}
