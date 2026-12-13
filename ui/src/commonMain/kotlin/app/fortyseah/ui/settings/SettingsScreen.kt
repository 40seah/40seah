package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import app.fortyseah.ui.model.RuleCards
import app.fortyseah.ui.model.TwilightValue
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.PageTitle
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.place.PlaceSearch
import app.fortyseah.ui.place.placeName
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.auto_save_explain
import app.fortyseah.ui.res.auto_save_off
import app.fortyseah.ui.res.auto_save_seconds
import app.fortyseah.ui.res.backup_last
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
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource

/** The Settings tab: one row per setting, each opening its own card. */
@Composable
fun SettingsScreen(
    model: AppModel,
    platform: Platform,
    modifier: Modifier = Modifier,
) {
    val revision = model.revision
    val settings = remember(revision) { model.halachic() }
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = Space.Large, end = Space.Large, bottom = Space.End),
    ) {
        PageTitle(stringResource(Res.string.tab_settings))
        val open = { kind: CardKind -> { model.open(Card(kind)) } }
        Section(stringResource(Res.string.section_general)) {
            if (platform.canChooseLanguage) {
                ListRow(
                    stringResource(Res.string.settings_language),
                    icon = LineIcon.GLOBE,
                    value = languageName(platform.language),
                    onClick = open(CardKind.LANGUAGE),
                )
            }
            val hebrew = remember(revision) { model.hebrewCalendar() }
            ListRow(
                stringResource(Res.string.settings_calendar),
                icon = LineIcon.CALENDAR,
                value = stringResource(if (hebrew) Res.string.calendar_hebrew else Res.string.calendar_civil),
                onClick = open(CardKind.CALENDAR),
            )
            ListRow(
                stringResource(Res.string.settings_auto_save),
                icon = LineIcon.TIMER,
                value = autoSaveText(model.autoSaveSeconds()),
                onClick = open(CardKind.AUTO_SAVE),
            )
        }
        Section(stringResource(Res.string.section_halacha)) {
            ListRow(
                stringResource(Res.string.settings_custom),
                icon = LineIcon.BOOK,
                value = presetName(settings.preset),
                onClick = open(CardKind.CUSTOM),
            )
            val review = remember(revision) { model.kavuahs().suggestions.size }
            ListRow(
                stringResource(Res.string.settings_kavua),
                icon = LineIcon.REPEAT,
                value =
                    if (review >
                        0
                    ) {
                        stringResource(Res.string.settings_kavua_to_review, review.toString())
                    } else {
                        null
                    },
                onClick = open(CardKind.KAVUA),
            )
            ListRow(
                stringResource(Res.string.settings_past_periods),
                icon = LineIcon.HISTORY,
                value = stringResource(Res.string.past_count, remember(revision) { model.sightingCount() }.toString()),
                onClick = open(CardKind.PAST_PERIODS),
            )
        }
        Section(stringResource(Res.string.section_places)) {
            ListRow(
                stringResource(Res.string.settings_home),
                icon = LineIcon.HOME,
                value =
                    remember(revision) { model.homePlace() }?.let { placeName(it) }
                        ?: stringResource(Res.string.home_none),
                onClick = open(CardKind.HOME),
            )
            ListRow(
                stringResource(Res.string.settings_place_lookup),
                icon = LineIcon.PIN,
                value = lookupName(model.placeLookup(), platform),
                onClick = open(CardKind.PLACE_LOOKUP),
            )
        }
        Section(stringResource(Res.string.section_reminders)) {
            val prefs = remember(revision) { model.notificationPrefs() }
            ListRow(
                stringResource(Res.string.settings_notifications),
                icon = LineIcon.BELL,
                onClick = open(CardKind.NOTIFICATIONS),
            )
            ListRow(
                stringResource(Res.string.settings_shabbos),
                icon = LineIcon.SUNSET,
                value = onOff(prefs.restStatus),
                onClick = open(CardKind.SHABBOS),
            )
            ListRow(
                stringResource(Res.string.settings_discreet),
                icon = LineIcon.EYE_OFF,
                value = onOff(prefs.discreet),
                onClick = open(CardKind.DISCREET),
            )
        }
        Section(stringResource(Res.string.section_privacy)) {
            ListRow(
                stringResource(Res.string.settings_app_lock),
                icon = LineIcon.LOCK,
                value = onOff(remember(revision) { model.appLock() }),
                onClick = open(CardKind.APP_LOCK),
            )
            if (platform.backupName != null) {
                // While backup is on, the row says when it last ran; otherwise On or Off.
                val record = remember(revision) { platform.backupRecord() }
                ListRow(
                    stringResource(Res.string.settings_backup),
                    icon = LineIcon.CLOUD,
                    value = onOff(record != null),
                    detail =
                        record?.last?.let {
                            stringResource(Res.string.backup_last, shortDateText(it, TimeZone.currentSystemDefault()))
                        },
                    onClick = open(CardKind.BACKUP),
                )
            }
            if (model.canExport()) {
                ListRow(
                    stringResource(Res.string.settings_export),
                    icon = LineIcon.EXPORT,
                    onClick = open(CardKind.EXPORT),
                )
            }
            ListRow(
                stringResource(Res.string.settings_deleted),
                icon = LineIcon.TRASH,
                onClick = open(CardKind.DELETED),
            )
        }
        Section(null) {
            ListRow(
                stringResource(Res.string.settings_about),
                icon = LineIcon.INFO,
                value = platform.appVersion,
                onClick = open(CardKind.ABOUT),
            )
        }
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
    when (card.kind) {
        CardKind.LANGUAGE -> {
            CardPage(stringResource(Res.string.settings_language), back) { LanguageChoices(platform) }
        }

        CardKind.CUSTOM -> {
            CardPage(stringResource(Res.string.settings_custom), back) { CustomCard(model) }
        }

        CardKind.RULE_GROUP -> {
            val group = card.group ?: return
            CardPage(stringResource(groupTitle(group)), back) { RuleGroupCard(model, group) }
        }

        CardKind.RULE -> {
            val key = card.rule ?: return
            CardPage(stringResource(ruleTitle(key)), back) { RuleEditor(model, key) }
        }

        CardKind.HOME -> {
            CardPage(stringResource(Res.string.settings_home), back) { HomeChoices(model, platform, onDone = back) }
        }

        CardKind.PLACE_LOOKUP -> {
            CardPage(stringResource(Res.string.settings_place_lookup), back) { PlaceLookupChoices(model, platform) }
        }

        CardKind.PAST_PERIODS -> {
            PastPeriodsCard(model, onBack = back, onDone = back)
        }

        CardKind.CALENDAR -> {
            CardPage(stringResource(Res.string.settings_calendar), back) { CalendarChoices(model) }
        }

        CardKind.AUTO_SAVE -> {
            CardPage(stringResource(Res.string.settings_auto_save), back) { AutoSaveChoices(model) }
        }

        CardKind.KAVUA -> {
            CardPage(stringResource(Res.string.settings_kavua), back) { KavuaChoices(model) }
        }

        CardKind.NOTIFICATIONS -> {
            CardPage(stringResource(Res.string.settings_notifications), back) { NotificationChoices(model, platform) }
        }

        CardKind.SHABBOS -> {
            CardPage(stringResource(Res.string.settings_shabbos), back) { ShabbosChoices(model) }
        }

        CardKind.DISCREET -> {
            CardPage(stringResource(Res.string.settings_discreet), back) { DiscreetChoices(model) }
        }

        CardKind.APP_LOCK -> {
            CardPage(stringResource(Res.string.settings_app_lock), back) { AppLockChoices(model, platform) }
        }

        CardKind.BACKUP -> {
            CardPage(stringResource(Res.string.settings_backup), back) { BackupChoices(model, platform) }
        }

        CardKind.DELETED -> {
            CardPage(stringResource(Res.string.settings_deleted), back) { RecentlyDeleted(model) }
        }

        CardKind.EXPORT -> {
            CardPage(stringResource(Res.string.settings_export), back) { ExportChoices(model, platform) }
        }

        CardKind.ABOUT -> {
            CardPage(stringResource(Res.string.settings_about), back) { AboutChoices(platform) }
        }

        CardKind.ZMANIM_CITY -> {
            CardPage(stringResource(Res.string.zmanim_other_city), back) {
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

@Composable
fun languageName(tag: String?): String =
    stringResource(
        when (tag) {
            "en" -> Res.string.lang_en
            "he" -> Res.string.lang_he
            "yi" -> Res.string.lang_yi
            else -> Res.string.language_system
        },
    )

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
    val current = platform.language
    ChoiceSection {
        listOf(null, "en", "he", "yi").forEach { tag ->
            ChoiceRow(languageName(tag), selected = current == tag, onClick = { platform.chooseLanguage(tag) })
        }
    }
}

/** The Custom card: the preset, then one row per topic, each opening a page of its rules. */
@Composable
private fun CustomCard(model: AppModel) {
    val settings = remember(model.revision) { model.halachic() }
    ChoiceSection {
        PresetId.entries.forEach { id ->
            ChoiceRow(presetName(id), selected = settings.preset == id, onClick = { model.choosePreset(id) })
        }
    }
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
            Section(null) { ToggleRow(stringResource(ruleTitle(key)), value == "true", { set(it.toString()) }) }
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
            ChoiceSection {
                kind.options.forEach { option ->
                    ChoiceRow(
                        stringResource(optionLabel(option)),
                        selected = value == option,
                        onClick = { set(option) },
                    )
                }
            }
        }

        RuleKind.Twilight -> {
            val t = TwilightValue.parse(value)
            ChoiceSection {
                ChoiceRow(
                    stringResource(Res.string.twilight_minutes),
                    selected = !t.degrees,
                    onClick = { if (t.degrees) set(t.switchUnit().encode()) },
                )
                ChoiceRow(
                    stringResource(Res.string.twilight_degrees),
                    selected = t.degrees,
                    onClick = { if (!t.degrees) set(t.switchUnit().encode()) },
                )
            }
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
    val p = LocalPalette.current
    val home = remember(model.revision) { model.homePlace() }
    Note(stringResource(Res.string.home_explain))
    if (home != null) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                placeName(home),
                style = MaterialTheme.typography.titleMedium,
                color = color(p.text),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { model.setHomePlace(null) }) {
                Text(stringResource(Res.string.home_remove), color = color(p.text))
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
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val lookup = remember(model.revision) { model.placeLookup() }
    var hasList by remember { mutableStateOf<Boolean?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PlaceListResult?>(null) }
    LaunchedEffect(Unit) { hasList = platform.hasPlaceList() }

    ChoiceSection {
        ChoiceRow(
            stringResource(Res.string.lookup_offline),
            selected = lookup == PlaceLookup.OFFLINE,
            onClick = { model.setPlaceLookup(PlaceLookup.OFFLINE) },
            note = stringResource(Res.string.lookup_offline_note),
        )
        val phone = platform.phoneLookupName
        if (phone != null) {
            ChoiceRow(
                phone,
                selected = lookup == PlaceLookup.PHONE,
                onClick = { model.setPlaceLookup(PlaceLookup.PHONE) },
                note = stringResource(Res.string.lookup_phone_note),
            )
        }
    }
    Spacer(Modifier.height(Space.Large))
    when {
        hasList == true -> {
            Note(stringResource(Res.string.places_ready))
        }

        hasList == false -> {
            Note(stringResource(Res.string.places_size))
            result?.let { failed ->
                Text(
                    stringResource(
                        when (failed) {
                            PlaceListResult.NO_CONNECTION -> Res.string.places_no_connection
                            PlaceListResult.REJECTED -> Res.string.places_rejected
                            else -> Res.string.places_failed
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = color(p.text),
                    modifier = Modifier.padding(vertical = Space.Small),
                )
            }
            OutlinedButton(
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
            ) {
                Text(
                    stringResource(
                        when {
                            downloading -> Res.string.places_downloading
                            result != null -> Res.string.places_try_again
                            else -> Res.string.places_download
                        },
                    ),
                    color = color(p.text),
                )
            }
        }
    }
}

/** The auto-save card: the countdown before a new entry saves itself, or off. */
@Composable
private fun AutoSaveChoices(model: AppModel) {
    val current = remember(model.revision) { model.autoSaveSeconds() }
    Note(stringResource(Res.string.auto_save_explain))
    ChoiceSection {
        AutoSave.CHOICES_SECONDS.forEach { seconds ->
            ChoiceRow(autoSaveText(seconds), current == seconds, onClick = { model.setAutoSaveSeconds(seconds) })
        }
    }
}

/** The Calendar card: civil or Hebrew months, and whether each square also shows the other calendar's date. */
@Composable
private fun CalendarChoices(model: AppModel) {
    val hebrew = remember(model.revision) { model.hebrewCalendar() }
    val other = remember(model.revision) { model.otherDates() }
    ChoiceSection {
        ChoiceRow(
            stringResource(Res.string.calendar_civil),
            selected = !hebrew,
            onClick = { model.setHebrewCalendar(false) },
        )
        ChoiceRow(
            stringResource(Res.string.calendar_hebrew),
            selected = hebrew,
            onClick = { model.setHebrewCalendar(true) },
        )
    }
    Section(null) { ToggleRow(stringResource(Res.string.calendar_other_dates), other, model::setOtherDates) }
}
