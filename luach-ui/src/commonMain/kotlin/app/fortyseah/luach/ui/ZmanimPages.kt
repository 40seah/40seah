package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fortyseah.design.model.Progress
import app.fortyseah.design.parts.ActionRow
import app.fortyseah.design.parts.ChoiceRow
import app.fortyseah.design.parts.ChoiceSection
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.GroupedChoices
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PictureIcon
import app.fortyseah.design.parts.QuestionPage
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.SoftOutline
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.res.setup_later_in_settings
import app.fortyseah.design.text.dateLineOrNull
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.onOff
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.model.ZmanChoice
import app.fortyseah.luach.ui.model.how
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.chanukah_candles
import app.fortyseah.luach.ui.res.chanukah_lead
import app.fortyseah.luach.ui.res.height_note
import app.fortyseah.luach.ui.res.netz_and_shkiah
import app.fortyseah.luach.ui.res.preset_changed
import app.fortyseah.luach.ui.res.preset_question
import app.fortyseah.luach.ui.res.preset_replace_confirm
import app.fortyseah.luach.ui.res.preset_replace_text
import app.fortyseah.luach.ui.res.preset_replace_title
import app.fortyseah.luach.ui.res.preset_undo
import app.fortyseah.luach.ui.res.tzeis_shabbos
import app.fortyseah.luach.ui.res.undo
import app.fortyseah.luach.ui.res.zman_changed
import app.fortyseah.luach.ui.res.zmanim_lead
import app.fortyseah.luach.ui.text.namedText
import app.fortyseah.luach.ui.text.namedTimeText
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.SunDay
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.measure
import app.fortyseah.zmanim.ui.OtherShitos
import app.fortyseah.zmanim.ui.ZmanimCard
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.model.howOf
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.zman_yours
import app.fortyseah.zmanim.ui.text.aboutText
import app.fortyseah.zmanim.ui.text.authorityText
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.measureText
import app.fortyseah.zmanim.ui.text.shitaText
import app.fortyseah.zmanim.ui.text.timeNote
import app.fortyseah.zmanim.ui.text.timeOrDash
import app.fortyseah.zmanim.ui.text.title
import app.fortyseah.zmanim.ui.text.warningText
import app.fortyseah.zmanim.ui.zmanimCardTitle
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** "Gra", or "Gra, 2 changed" once he changed some of its zmanim. */
@Composable
internal fun presetText(
    preset: ZmanimPreset,
    changed: Int,
): String {
    val name = authorityText(preset.authority)
    return if (changed == 0) name else stringResource(Res.string.preset_changed, name, "$changed")
}

/** The presets to pick from under their groups' headings, the [chosen] one marked with how many zmanim he [changed]. */
@Composable
private fun PresetChoices(
    chosen: ZmanimPreset,
    changed: Int = 0,
    onPick: (ZmanimPreset) -> Unit,
) = GroupedChoices(
    ZmanimPreset.ALL,
    chosen,
    { presetText(it, if (it == chosen) changed else 0) },
    group = { stringResource(it.group.title) },
    onPick = onPick,
)

/** What the sun does [today] at [place], read again whenever a setting changes. */
@Composable
private fun LuachModel.rememberSun(
    place: Place,
    today: LocalDate,
): SunDay = remember(revision, place, today) { shitos.clock.sunDay(today, place) }

/** The first run's last question: whose shitos he goes by, the first of them marked. */
@Composable
internal fun PresetQuestion(
    model: LuachModel,
    progress: Progress,
    onBack: (() -> Unit)?,
) = QuestionPage(
    stringResource(Res.string.preset_question),
    stringResource(DesignRes.string.setup_later_in_settings),
    picture = { PictureIcon(SoftOutline.TWELVE, LineIcon.CLOCK) },
    progress,
    onBack,
    onNext = model::endQuestions,
    onSkip = model::endQuestions,
) { PresetChoices(remember(model.revision) { model.shitos.preset }, onPick = model.shitos::pick) }

/** Settings, Zmanim: the presets, then every zman with its shita and its time today. */
@Composable
internal fun ZmanimPage(
    model: LuachModel,
    place: Place,
    today: LocalDate,
) {
    val shitos = model.shitos
    val changed = remember(model.revision) { shitos.changed() }
    val preset = remember(model.revision) { shitos.preset }
    val replace =
        askToReplace(
            model,
            place,
            changed,
            stringResource(Res.string.preset_replace_title),
            stringResource(Res.string.preset_replace_confirm),
        )
    val undo =
        askToReplace(
            model,
            place,
            changed,
            stringResource(Res.string.preset_undo),
            stringResource(Res.string.undo),
        )
    Note(stringResource(Res.string.zmanim_lead))
    PresetChoices(preset, changed.size) { picked ->
        when {
            picked == preset -> Unit
            changed.isEmpty() -> shitos.pick(picked)
            else -> replace(picked)
        }
    }
    if (changed.isNotEmpty()) ActionRow(stringResource(Res.string.preset_undo)) { undo(preset) }
    val sun = model.rememberSun(place, today).kind

    @Composable
    fun ZmanLine(key: String) {
        val at = remember(key, model.revision, place, today) { shitos.timeOf(key, today, place) }
        val isChanged = stringResource(Res.string.zman_changed).takeIf { key in changed }
        val note = if (at == null && !shitos.isDaily(key)) null else timeNote(at, today, place, sun)
        val chosen = chosenText(shitos, key, place) { howText(How.ByShita(it)) }
        ListRow(
            zmanName(zmanimCardTitle(key)),
            detail = dateLineText(listOfNotNull(chosen, isChanged, note)),
            value = at?.let { timeText(it, place.timeZone) },
            valueAtEnd = true,
            onClick = { model.pages.push(LuachPage.OfZman(key)) },
        )
    }
    Section(null) { ZmanChoice.DAILY.forEach { ZmanLine(it) } }
    Section(null) {
        ZmanChoice.OCCASIONAL.forEach { ZmanLine(it) }
        ListRow(
            stringResource(Res.string.chanukah_candles),
            detail = howText(remember(model.revision) { shitos.chanukah }.how),
            onClick = { model.pages.push(LuachPage.Card.CHANUKAH) },
        )
    }
    // Where the height changes nothing there is nothing to pick.
    if (model.rememberCanGoByHeight(place) == true) {
        NetzAndShkiah(model, place, today, stringResource(Res.string.netz_and_shkiah))
    }
    HelpRow(model, HelpTopic.ROUNDING)
}

/** A page's [content] for the day of the sheet it was opened from, which it then says, or for [today]. */
@Composable
internal fun OnDayShown(
    model: LuachModel,
    today: LocalDate,
    content: @Composable (LocalDate) -> Unit,
) {
    val opened = model.openZman?.second
    opened?.let { Note(shortDateText(it)) }
    content(opened ?: today)
}

/** Whether netz and shkiah can go by the height of [place]; null until that was read. */
@Composable
internal fun LuachModel.rememberCanGoByHeight(place: Place): Boolean? {
    var isRead by remember(place) { mutableStateOf(false) }
    LaunchedEffect(place) {
        learnHeight(place)
        isRead = true
    }
    val can = remember(revision, place) { shitos.canGoByHeight(place) }
    return can.takeIf { can || isRead }
}

/** Whether netz and shkiah are at sea level or from the height of his town, each with its times on [date]. */
@Composable
internal fun NetzAndShkiah(
    model: LuachModel,
    place: Place,
    date: LocalDate,
    title: String?,
) {
    val shitos = model.shitos
    val clocks = remember(model.revision) { listOf(false, true).associateWith(shitos::clock) }
    Choices(
        clocks.keys.toList(),
        remember(model.revision) { shitos.byHeight },
        { howText(checkNotNull(howOf(Zman.SUNRISE, null, clocks.getValue(it), place))) },
        title = title,
        note = {
            val times = remember(clocks, place, date) { clocks.getValue(it).sunDay(date, place).times }
            listOf(Zman.SUNRISE, Zman.SUNSET)
                .map { namedTimeText(it.title, timeOrDash(it.on(times), place.timeZone)) }
                .joinToString("\n")
        },
        onPick = { shitos.byHeight = it },
    )
    Note(stringResource(Res.string.height_note))
    HelpRow(model, HelpTopic.HEIGHT)
}

/** What the zman with zmanim table [key] goes by: its shita, told by [shitaName], its minutes, or "Off". */
@Composable
private fun chosenText(
    shitos: ShitosKeeper,
    key: String,
    place: Place,
    shitaName: @Composable (Shita) -> String = { shitaText(it) },
): String =
    if (key == CalendarTime.CANDLE_LIGHTING.key) {
        howText(checkNotNull(howOf(Zman.CANDLE_LIGHTING, null, shitos.clock, place)))
    } else {
        shitos.choice(key).chosen?.let { shitaName(it) } ?: onOff(false)
    }

/** Asks by its [title] before a preset takes the place of the zmanim he [changed], and names them. */
@Composable
private fun askToReplace(
    model: LuachModel,
    place: Place,
    changed: List<String>,
    title: String,
    confirm: String,
): (ZmanimPreset) -> Unit =
    askFirst(
        { title },
        confirm,
        lines = { picked ->
            listOf(stringResource(Res.string.preset_replace_text, authorityText(picked.authority))) +
                changed.map { key ->
                    dateLineText(zmanName(zmanimCardTitle(key)), chosenText(model.shitos, key, place))
                }
        },
        onConfirm = model.shitos::pick,
    )

/** The page of the zman with zmanim table [key]: its shitos, his and the common ones first, or its minutes. */
@Composable
internal fun ZmanPage(
    model: LuachModel,
    key: String,
    place: Place,
    now: Instant,
) {
    val shitos = model.shitos
    if (key == CalendarTime.CANDLE_LIGHTING.key) {
        val rules = remember(model.revision) { shitos.rules }
        val note = chosenText(shitos, key, place)
        val ofSheet =
            model.openZman?.second?.let { day ->
                // What the sheet has, in its words.
                val fact =
                    remember(day, model.revision, place, now) { model.zmanFacts(place, now)(Zman.CANDLE_LIGHTING, day) }
                namedText(shortDateText(day), timeAndNote(fact.at, place, timeNote(fact, place)))
            }
        ZmanimCard(
            key,
            rules,
            emptyMap(),
            emptyMap(),
            place,
            now,
            note,
            shitos::saveRules,
            onShitos = { _, _ -> },
            candlesGive = ofSheet,
        )
        return
    }
    val choice = remember(key, model.revision) { shitos.choice(key) }
    OnDayShown(model, place.dateOf(now)) { date ->
        when (val zman = choice.zman) {
            is Zman -> Note(stringResource(Res.string.tzeis_shabbos, measureText(ZmanimPreset.END_OF_SHABBOS.measure)))
            is LuachZman -> if (zman.isOccasional) Note(aboutText(zman))
        }
        ChoiceSection {
            if (choice.canBeOff) {
                ChoiceRow(onOff(false), selected = choice.chosen == null, onClick = { shitos.choose(choice, null) })
            }
            ShitaRows(model, choice, choice.chosen, place, date) { model.choose(choice, it, date, place) }
        }
    }
}

/** The shitos of [choice] to pick from, the [picked] and the common ones first, each with its time on [date]. */
@Composable
internal fun ShitaRows(
    model: LuachModel,
    choice: ZmanChoice,
    picked: Shita?,
    place: Place,
    date: LocalDate,
    onPick: (Shita) -> Unit,
) {
    val times =
        remember(choice, place, date) { model.shitos.times(choice, choice.common + choice.others, date, place) }
    // The one he comes with stays at the top while he picks, so that no row moves under his finger.
    val his = remember(choice.zman) { listOfNotNull(picked) }
    val sun = model.rememberSun(place, date).kind

    @Composable
    fun ShitaRow(shita: Shita) {
        val at = times[shita]
        val said =
            listOfNotNull(
                if (shita == choice.chosen) stringResource(ZmanimRes.string.zman_yours) else null,
                if (at == null &&
                    choice.zman.isOccasional
                ) {
                    null
                } else {
                    timeAndNote(at, place, timeNote(at, date, place, sun))
                },
                warningText(shita.warning),
            )
        ChoiceRow(shitaText(shita), shita == picked, onClick = { onPick(shita) }, note = dateLineOrNull(said))
    }

    @Composable
    fun Rows(rows: List<Shita>) =
        (rows - his.toSet()).sortedWith(compareBy(nullsLast()) { times[it] }).forEach { ShitaRow(it) }
    his.forEach { ShitaRow(it) }
    Rows(choice.common)
    OtherShitos((choice.others - his.toSet()).size) { Rows(choice.others) }
}

/** The time [at] and the [note] beside it, for a row that has no column of times; one of the two at least. */
@Composable
private fun timeAndNote(
    at: Instant?,
    place: Place,
    note: String?,
): String = dateLineText(listOfNotNull(at?.let { timeText(it, place.timeZone) }, note))

/** When Chanukah candles are lit on a weekday, each choice with its time today. */
@Composable
internal fun ChanukahPage(
    model: LuachModel,
    place: Place,
    today: LocalDate,
) {
    val shitos = model.shitos
    val day = model.rememberSun(place, today)
    Note(stringResource(Res.string.chanukah_lead))
    Choices(
        ChanukahLighting.entries,
        remember(model.revision) { shitos.chanukah },
        { howText(it.how) },
        note = {
            val at = it.on(day.times)
            timeAndNote(at, place, timeNote(at, today, place, day.kind))
        },
        onPick = { shitos.chanukah = it },
    )
    HelpRow(model, HelpTopic.CHANUKAH)
}
