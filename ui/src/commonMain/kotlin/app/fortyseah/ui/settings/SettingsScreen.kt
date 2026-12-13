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
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.RuleKind
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.PlaceListResult
import app.fortyseah.ui.Platform
import app.fortyseah.ui.extras.AboutChoices
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.RuleCards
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
import app.fortyseah.ui.res.calendar_civil
import app.fortyseah.ui.res.calendar_hebrew
import app.fortyseah.ui.res.calendar_other_dates
import app.fortyseah.ui.res.custom_locked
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
import app.fortyseah.ui.res.preset_custom
import app.fortyseah.ui.res.preset_standard
import app.fortyseah.ui.res.rule_invalid
import app.fortyseah.ui.res.section_general
import app.fortyseah.ui.res.section_halacha
import app.fortyseah.ui.res.section_places
import app.fortyseah.ui.res.section_privacy
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.res.settings_about
import app.fortyseah.ui.res.settings_app_lock
import app.fortyseah.ui.res.settings_auto_save
import app.fortyseah.ui.res.settings_backup
import app.fortyseah.ui.res.settings_calendar
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_deleted
import app.fortyseah.ui.res.settings_discreet
import app.fortyseah.ui.res.settings_export
import app.fortyseah.ui.res.settings_home
import app.fortyseah.ui.res.settings_kavua
import app.fortyseah.ui.res.settings_kavua_to_review
import app.fortyseah.ui.res.settings_language
import app.fortyseah.ui.res.settings_notifications
import app.fortyseah.ui.res.settings_past_periods
import app.fortyseah.ui.res.settings_place_lookup
import app.fortyseah.ui.res.settings_shabbos
import app.fortyseah.ui.res.tab_settings
import app.fortyseah.ui.res.twilight_degrees
import app.fortyseah.ui.res.twilight_minutes
import app.fortyseah.ui.res.zmanim_other_city
import app.fortyseah.ui.text.kavuaText
import app.fortyseah.ui.theme.LineIcon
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
        Section(stringResource(Res.string.section_general)) {
            LanguageRow(platform, open(CardKind.LANGUAGE))
            val hebrew = remember(revision) { model.hebrewCalendar() }
            CardRow(CardKind.CALENDAR, open, calendarName(hebrew))
            CardRow(CardKind.AUTO_SAVE, open, autoSaveText(model.autoSaveSeconds()))
        }
        Section(stringResource(Res.string.section_halacha)) {
            PresetRow(model, open(CardKind.CUSTOM))
            val review = remember(revision) { model.kavuahs().suggestions.size }
            CardRow(
                CardKind.KAVUA,
                open,
                stringResource(Res.string.settings_kavua_to_review, review.toString()).takeIf { review > 0 },
            )
            PastPeriodsRow(model, open(CardKind.PAST_PERIODS))
        }
        Section(stringResource(Res.string.section_places)) {
            HomeRow(model, open(CardKind.HOME))
            CardRow(CardKind.PLACE_LOOKUP, open, lookupName(model.placeLookup(), platform))
        }
        Section(stringResource(Res.string.section_reminders)) {
            val prefs = remember(revision) { model.notificationPrefs() }
            CardRow(CardKind.NOTIFICATIONS, open)
            CardRow(CardKind.SHABBOS, open, onOff(prefs.on(ReminderKind.REST_STATUS)))
            CardRow(CardKind.DISCREET, open, onOff(prefs.discreet))
        }
        Section(stringResource(Res.string.section_privacy)) {
            CardRow(CardKind.APP_LOCK, open, onOff(remember(revision) { model.appLock() }))
            if (platform.backupName != null) {
                // While backup is on, the row says when it last ran; otherwise On or Off.
                val record = remember(revision) { platform.backupRecord() }
                CardRow(CardKind.BACKUP, open, onOff(record != null), record?.let { backupLastText(it, short = true) })
            }
            if (model.canExport()) CardRow(CardKind.EXPORT, open)
            CardRow(CardKind.DELETED, open)
        }
        Section(null) { CardRow(CardKind.ABOUT, open, platform.appVersion) }
    }
}

/** A row that opens a card, with the card's title and icon. */
@Composable
private fun CardRow(
    kind: CardKind,
    open: (CardKind) -> () -> Unit,
    value: String? = null,
    detail: String? = null,
) = ListRow(cardTitle(Card(kind)), icon = cardIcon(kind), detail = detail, value = value, onClick = open(kind))

/** The Language row, shown only where the app can choose its own language; [onClick] opens it. */
@Composable
fun LanguageRow(
    platform: Platform,
    onClick: () -> Unit,
) {
    if (!platform.canChooseLanguage) return
    ListRow(
        cardTitle(Card(CardKind.LANGUAGE)),
        icon = cardIcon(CardKind.LANGUAGE),
        value = languageName(platform.language),
        onClick = onClick,
    )
}

/** The Home location row; [onClick] opens it. */
@Composable
fun HomeRow(
    model: AppModel,
    onClick: () -> Unit,
) = ListRow(
    cardTitle(Card(CardKind.HOME)),
    icon = cardIcon(CardKind.HOME),
    value =
        remember(model.revision) { model.homePlace() }?.let { placeName(it) } ?: stringResource(Res.string.home_none),
    onClick = onClick,
)

/** The rules row, naming the preset; without [onClick] it only shows, as on the first run. */
@Composable
fun PresetRow(
    model: AppModel,
    onClick: (() -> Unit)?,
) = ListRow(
    cardTitle(Card(CardKind.CUSTOM)),
    icon = cardIcon(CardKind.CUSTOM),
    value = presetName(remember(model.revision) { model.halachic() }.preset),
    onClick = onClick,
)

/** The Past periods row, with how many are saved; [onClick] opens it. */
@Composable
fun PastPeriodsRow(
    model: AppModel,
    onClick: () -> Unit,
) = ListRow(
    cardTitle(Card(CardKind.PAST_PERIODS)),
    icon = cardIcon(CardKind.PAST_PERIODS),
    value = stringResource(Res.string.past_count, remember(model.revision) { model.sightingCount() }.toString()),
    onClick = onClick,
)

/** A card's title: its own, or the rule's or topic's it opens. */
@Composable
fun cardTitle(card: Card): String =
    when (card.kind) {
        CardKind.RULE_GROUP -> card.group?.let { stringResource(groupTitle(it)) }.orEmpty()
        CardKind.RULE -> stringResource(ruleTitle(card.rule.orEmpty()))
        CardKind.LANGUAGE -> stringResource(Res.string.settings_language)
        CardKind.CUSTOM -> stringResource(Res.string.settings_custom)
        CardKind.HOME -> stringResource(Res.string.settings_home)
        CardKind.PLACE_LOOKUP -> stringResource(Res.string.settings_place_lookup)
        CardKind.PAST_PERIODS -> stringResource(Res.string.settings_past_periods)
        CardKind.CALENDAR -> stringResource(Res.string.settings_calendar)
        CardKind.AUTO_SAVE -> stringResource(Res.string.settings_auto_save)
        CardKind.KAVUA -> stringResource(Res.string.settings_kavua)
        CardKind.NOTIFICATIONS -> stringResource(Res.string.settings_notifications)
        CardKind.SHABBOS -> stringResource(Res.string.settings_shabbos)
        CardKind.DISCREET -> stringResource(Res.string.settings_discreet)
        CardKind.APP_LOCK -> stringResource(Res.string.settings_app_lock)
        CardKind.BACKUP -> stringResource(Res.string.settings_backup)
        CardKind.EXPORT -> stringResource(Res.string.settings_export)
        CardKind.DELETED -> stringResource(Res.string.settings_deleted)
        CardKind.ABOUT -> stringResource(Res.string.settings_about)
        CardKind.ZMANIM_CITY -> stringResource(Res.string.zmanim_other_city)
    }

/** A card's icon on its Settings row. */
private fun cardIcon(kind: CardKind): LineIcon? =
    when (kind) {
        CardKind.LANGUAGE -> LineIcon.GLOBE
        CardKind.CALENDAR -> LineIcon.CALENDAR
        CardKind.AUTO_SAVE -> LineIcon.TIMER
        CardKind.CUSTOM -> LineIcon.BOOK
        CardKind.KAVUA -> LineIcon.REPEAT
        CardKind.PAST_PERIODS -> LineIcon.HISTORY
        CardKind.HOME -> LineIcon.HOME
        CardKind.PLACE_LOOKUP -> LineIcon.PIN
        CardKind.NOTIFICATIONS -> LineIcon.BELL
        CardKind.SHABBOS -> LineIcon.SUNSET
        CardKind.DISCREET -> LineIcon.EYE_OFF
        CardKind.APP_LOCK -> LineIcon.LOCK
        CardKind.BACKUP -> LineIcon.CLOUD
        CardKind.EXPORT -> LineIcon.EXPORT
        CardKind.DELETED -> LineIcon.TRASH
        CardKind.ABOUT -> LineIcon.INFO
        CardKind.RULE_GROUP, CardKind.RULE, CardKind.ZMANIM_CITY -> null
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

            CardKind.CUSTOM -> {
                CustomCard(model)
            }

            CardKind.RULE_GROUP -> {
                card.group?.let { RuleGroupCard(model, it) }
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

            CardKind.PAST_PERIODS -> {}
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
fun presetName(preset: PresetId): String =
    stringResource(if (preset == PresetId.CUSTOM) Res.string.preset_custom else Res.string.preset_standard)

@Composable
private fun lookupName(
    lookup: PlaceLookup,
    platform: Platform,
): String =
    if (lookup == PlaceLookup.PHONE) {
        platform.phoneLookupName ?: stringResource(Res.string.lookup_offline)
    } else {
        stringResource(Res.string.lookup_offline)
    }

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

/** The Custom card: the preset, then one row per topic, each opening a page of its rules. */
@Composable
private fun CustomCard(model: AppModel) {
    val settings = remember(model.revision) { model.halachic() }
    Choices(PresetId.entries, settings.preset, { presetName(it) }, onPick = model::choosePreset)
    if (!settings.isEditable) Note(stringResource(Res.string.custom_locked))
    Section(null) {
        RuleGroup.entries.forEach { group ->
            ListRow(
                stringResource(groupTitle(group)),
                onClick = { model.open(Card(CardKind.RULE_GROUP, group = group)) },
            )
        }
    }
}

/** One topic's rules, each opening its own card; only Custom can change them, but every value can be seen. */
@Composable
private fun RuleGroupCard(
    model: AppModel,
    group: RuleGroup,
) {
    val settings = remember(model.revision) { model.halachic() }
    if (!settings.isEditable) Note(stringResource(Res.string.custom_locked))
    Section(null) {
        RuleCards.all.filter { it.group == group }.forEach { rule ->
            // Every value can be seen; only Custom opens a rule to change it.
            ListRow(
                stringResource(ruleTitle(rule.key)),
                value = ruleValueText(rule.kind, RuleCards.value(settings, rule.key)),
                onClick = if (settings.isEditable) ({ model.open(Card(CardKind.RULE, rule.key)) }) else null,
            )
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
    val rule = RuleCards.of(key)
    val value = RuleCards.value(settings, key)
    var refused by remember(key) { mutableStateOf(false) }
    val set: (String) -> Unit = { refused = !model.setRule(key, it) }
    when (val kind = rule.kind) {
        RuleKind.Toggle -> {
            SwitchCard(stringResource(ruleTitle(key)), value == "true", { set(it.toString()) })
        }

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
}

/**
 * The Veses kavua card: patterns to accept or ignore (never kept without a decision unless the rules say a simple
 * one sets by itself), then each veses kavua with its own onah beinonis switch.
 */
@Composable
private fun KavuaChoices(model: AppModel) {
    val state = remember(model.revision) { model.kavuahs() }
    val defaultCancels = remember(model.revision) { !model.halachic().vestos.onahBeinonisWithKavua }
    Note(stringResource(Res.string.kavua_explain))
    if (state.suggestions.isEmpty() && state.kavuahs.isEmpty()) Note(stringResource(Res.string.kavua_none))
    if (state.suggestions.isNotEmpty()) {
        Section(stringResource(Res.string.kavua_suggested)) {
            state.suggestions.forEach { pattern ->
                // The pattern, with Accept and Ignore on a line of their own under it: they would squeeze the text.
                Column {
                    RowFrame(Modifier, icon = null, title = kavuaText(pattern), detail = null)
                    Row(Modifier.padding(horizontal = Space.Small)) {
                        QuietButton(stringResource(Res.string.kavua_accept), {
                            model.decideKavua(pattern, KavuaChoice.ACCEPTED)
                        })
                        QuietButton(stringResource(Res.string.kavua_ignore), {
                            model.decideKavua(pattern, KavuaChoice.IGNORED)
                        })
                    }
                }
            }
        }
    }
    state.kavuahs.forEachIndexed { i, kavua ->
        val pattern = kavua.pattern
        val labels =
            listOfNotNull(
                stringResource(Res.string.kavua_automatic).takeIf { kavua.automatic },
                stringResource(Res.string.kavua_uprooted).takeIf { kavua.uprooted },
            )
        // One card for each veses kavua in effect: what it is, its onah beinonis switch, and Stop.
        Section(stringResource(Res.string.kavua_in_effect).takeIf { i == 0 }) {
            RowFrame(
                Modifier,
                icon = null,
                title = kavuaText(pattern),
                detail = labels.joinToString(" · ").ifEmpty { null },
            )
            if (!kavua.uprooted) {
                ToggleRow(
                    stringResource(Res.string.kavua_cancels_beinonis),
                    kavua.cancelsOnahBeinonis,
                    { model.decideKavua(pattern, KavuaChoice.ACCEPTED, it.takeIf { c -> c != defaultCancels }) },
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
            RowFrame(Modifier, icon = null, title = placeName(home), detail = null) {
                QuietButton(stringResource(Res.string.home_remove), { model.setHomePlace(null) })
            }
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
                if (it ==
                    PlaceLookup.PHONE
                ) {
                    Res.string.lookup_phone_note
                } else {
                    Res.string.lookup_offline_note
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

/** The Calendar card: civil or Hebrew months, and whether each square also shows the other calendar's date. */
@Composable
private fun CalendarChoices(model: AppModel) {
    val hebrew = remember(model.revision) { model.hebrewCalendar() }
    val other = remember(model.revision) { model.otherDates() }
    Choices(listOf(false, true), hebrew, { calendarName(it) }, onPick = model::setHebrewCalendar)
    SwitchCard(stringResource(Res.string.calendar_other_dates), other, model::setOtherDates)
}
