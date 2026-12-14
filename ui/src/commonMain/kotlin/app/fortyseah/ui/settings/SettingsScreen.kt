package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.engine.place.PlaceLookup
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RuleKind
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Flag
import app.fortyseah.ui.PlaceListResult
import app.fortyseah.ui.Platform
import app.fortyseah.ui.extras.AboutChoices
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.TwilightValue
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.OutlineButton
import app.fortyseah.ui.parts.PageTitle
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.place.PlaceSearch
import app.fortyseah.ui.place.placeName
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
import app.fortyseah.ui.res.past_count
import app.fortyseah.ui.res.places_download
import app.fortyseah.ui.res.places_downloading
import app.fortyseah.ui.res.places_failed
import app.fortyseah.ui.res.places_no_connection
import app.fortyseah.ui.res.places_ready
import app.fortyseah.ui.res.places_rejected
import app.fortyseah.ui.res.places_size
import app.fortyseah.ui.res.places_try_again
import app.fortyseah.ui.res.rule_invalid
import app.fortyseah.ui.res.section_general
import app.fortyseah.ui.res.section_halacha
import app.fortyseah.ui.res.section_help
import app.fortyseah.ui.res.section_places
import app.fortyseah.ui.res.section_privacy
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_kavua_to_review
import app.fortyseah.ui.res.tab_settings
import app.fortyseah.ui.res.twilight_degrees
import app.fortyseah.ui.res.twilight_minutes
import app.fortyseah.ui.text.kavuaText
import app.fortyseah.ui.theme.Space
import kotlinx.coroutines.launch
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
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = Space.Large, end = Space.Large, bottom = Space.End),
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
            val hebrew = remember(revision) { model.flag(Flag.HEBREW_CALENDAR) }
            Opens(CardKind.CALENDAR, calendarName(hebrew))
            Opens(CardKind.AUTO_SAVE, autoSaveText(model.autoSaveSeconds()))
            Opens(CardKind.BEDIKOS, onOff(remember(revision) { !model.flag(Flag.BEDIKAH_TICKS_HIDDEN) }))
        }
        Section(stringResource(Res.string.section_halacha)) {
            PresetRow(model, open(CardKind.MINHAG))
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
            Opens(CardKind.APP_LOCK, onOff(remember(revision) { model.flag(Flag.APP_LOCK) }))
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
                    canSearch = model::canSearch,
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
    Choices(
        PresetId.entries,
        settings.preset,
        { presetName(it) },
        note = { preset ->
            stringResource(Res.string.custom_based_on, presetName(settings.base))
                .takeIf { preset == PresetId.CUSTOM && settings.isEditable }
        },
    ) { preset ->
        model.choosePreset(preset)
        if (preset == PresetId.CUSTOM) custom()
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
    SettingsCodec.rules.groupBy { it.group }.forEach { (group, rules) ->
        Section(stringResource(groupTitle(group))) {
            rules.forEach { rule ->
                ListRow(
                    stringResource(ruleTitle(rule.key)),
                    value = ruleValueText(rule.kind, rule.value(settings)),
                    onClick = if (settings.isEditable) ({ model.open(Card(CardKind.RULE, rule.key)) }) else null,
                )
            }
        }
    }
}

/** One rule's card. Each change is saved at once; a refused value leaves the rule as it was and says why. */
@Composable
private fun RuleEditor(
    model: AppModel,
    key: String,
) {
    val settings = remember(model.revision) { model.halachic() }
    val rule = SettingsCodec.rule(key)
    val value = rule.value(settings)
    var refused by remember(key) { mutableStateOf(false) }
    val set: (String) -> Unit = { refused = !model.setRule(key, it) }
    when (val kind = rule.kind) {
        is RuleKind.Number -> {
            val n = value.toInt()
            Stepper(
                value = value,
                canDown = n > kind.range.first,
                canUp = n < kind.range.last,
                onDown = { set((n - 1).toString()) },
                onUp = { set((n + 1).toString()) },
            )
        }

        is RuleKind.Choice -> {
            Choices(kind.options, value, { stringResource(optionLabel(it)) }, onPick = set)
        }

        RuleKind.Twilight -> {
            val t = TwilightValue.parse(value)
            Choices(
                listOf(false, true),
                t.degrees,
                { stringResource(if (it) Res.string.twilight_degrees else Res.string.twilight_minutes) },
            ) { if (it != t.degrees) set(t.switchUnit().encode()) }
            Stepper(
                value = ruleValueText(kind, value),
                canDown = true,
                canUp = true,
                onDown = { set(t.step(up = false).encode()) },
                onUp = { set(t.step(up = true).encode()) },
            )
        }
    }
    if (refused) Note(stringResource(Res.string.rule_invalid))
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
        canSearch = model::canSearch,
        currentPlace = model.currentPlace,
        canRequestLocation = platform.canRequestLocation,
        onRequestLocation = platform::requestLocation,
        onPick = {
            model.setHomePlace(it)
            onDone()
        },
    )
}

/** The place lookup card: Local, with its one download, or the phone's own lookup. */
@Composable
fun PlaceLookupChoices(
    model: AppModel,
    platform: Platform,
) {
    val scope = rememberCoroutineScope()
    val lookup = remember(model.revision) { model.placeLookup() }
    var hasList by remember { mutableStateOf<Boolean?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PlaceListResult?>(null) }
    LaunchedEffect(Unit) { hasList = platform.hasPlaceList() }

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
    Spacer(Modifier.height(Space.Large))
    when {
        hasList == true -> {
            Note(stringResource(Res.string.places_ready))
        }

        hasList == false -> {
            Note(stringResource(Res.string.places_size))
            result?.let { failed ->
                Note(
                    stringResource(
                        when (failed) {
                            PlaceListResult.NO_CONNECTION -> Res.string.places_no_connection
                            PlaceListResult.REJECTED -> Res.string.places_rejected
                            else -> Res.string.places_failed
                        },
                    ),
                )
            }
            OutlineButton(
                stringResource(
                    when {
                        downloading -> Res.string.places_downloading
                        result != null -> Res.string.places_try_again
                        else -> Res.string.places_download
                    },
                ),
                enabled = !downloading,
                onClick = {
                    downloading = true
                    scope.launch {
                        val done = platform.downloadPlaceList()
                        downloading = false
                        if (done == PlaceListResult.DONE) {
                            hasList = true
                            result = null
                            model.placesChanged()
                        } else {
                            result = done
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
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
        remember(model.revision) { !model.flag(Flag.BEDIKAH_TICKS_HIDDEN) },
        { model.setFlag(Flag.BEDIKAH_TICKS_HIDDEN, !it) },
    )
}

/** The Calendar card: civil or Hebrew months, and whether each square also shows the other calendar's date. */
@Composable
private fun CalendarChoices(model: AppModel) {
    val hebrew = remember(model.revision) { model.flag(Flag.HEBREW_CALENDAR) }
    val other = remember(model.revision) { model.flag(Flag.OTHER_DATES) }
    Choices(listOf(false, true), hebrew, { calendarName(it) }, onPick = { model.setFlag(Flag.HEBREW_CALENDAR, it) })
    SwitchCard(stringResource(Res.string.calendar_other_dates), other, { model.setFlag(Flag.OTHER_DATES, it) })
}
