package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.ActionRow
import app.fortyseah.design.parts.ChoiceRow
import app.fortyseah.design.parts.ChoiceSection
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.FoldedRows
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
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.model.ZmanChoice
import app.fortyseah.luach.ui.model.title
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.chanukah_candles
import app.fortyseah.luach.ui.res.chanukah_lead
import app.fortyseah.luach.ui.res.hide
import app.fortyseah.luach.ui.res.preset_changed
import app.fortyseah.luach.ui.res.preset_question
import app.fortyseah.luach.ui.res.preset_replace
import app.fortyseah.luach.ui.res.preset_replace_text
import app.fortyseah.luach.ui.res.preset_replace_title
import app.fortyseah.luach.ui.res.preset_undo
import app.fortyseah.luach.ui.res.show
import app.fortyseah.luach.ui.res.zman_all_shitos
import app.fortyseah.luach.ui.res.zman_yours
import app.fortyseah.luach.ui.res.zmanim_lead
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.ui.ZmanimCard
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.text.authorityText
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.shitaNote
import app.fortyseah.zmanim.ui.text.shitaText
import app.fortyseah.zmanim.ui.zmanimCardTitle
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** "Gra", or "Gra, 2 changed" once he changed some of its zmanim. */
@Composable
internal fun presetText(
    preset: ZmanimPreset,
    changed: Int,
): String {
    val name = authorityText(preset.authority)
    return if (changed == 0) name else stringResource(Res.string.preset_changed, name, "$changed")
}

/** The [presets] to pick from, the [chosen] one marked; a group has a heading of its own over it and those in it. */
@Composable
internal fun PresetChoices(
    presets: List<ZmanimPreset>,
    chosen: ZmanimPreset,
    changed: Int = 0,
    onPick: (ZmanimPreset) -> Unit,
) {
    val label = @Composable { preset: ZmanimPreset -> presetText(preset, if (preset == chosen) changed else 0) }
    val groups = presets.mapNotNull { it.within }.distinct()
    Choices(presets.filter { it.within == null && it !in groups }, chosen, label, onPick = onPick)
    groups.forEach { group ->
        val inside = listOf(group) + presets.filter { it.within == group }
        Choices(inside, chosen, label, authorityText(group.authority), onPick = onPick)
    }
}

/** The first run's last question: whose shitos he goes by, the first of them marked. */
@Composable
internal fun PresetQuestion(
    model: LuachModel,
    step: SetupStep,
) = QuestionPage(
    stringResource(Res.string.preset_question),
    stringResource(DesignRes.string.setup_later_in_settings),
    picture = { PictureIcon(SoftOutline.TWELVE, LineIcon.CLOCK) },
    model.progress(step),
    model.stepBack(step),
    onNext = model::endSetup,
    skippable = true,
) { PresetChoices(ZmanimPreset.ALL, remember(model.revision) { model.shitos.preset }, onPick = model.shitos::pick) }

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
    val replace = askToReplace(model, changed)
    Note(stringResource(Res.string.zmanim_lead))
    PresetChoices(ZmanimPreset.ALL, preset, changed.size) { picked ->
        when {
            picked == preset -> Unit
            changed.isEmpty() -> shitos.pick(picked)
            else -> replace(picked)
        }
    }
    if (changed.isNotEmpty()) ActionRow(stringResource(Res.string.preset_undo), shitos::undoChanges)

    @Composable
    fun ZmanLine(key: String) {
        val at = remember(key, model.revision, place, today) { shitos.timeOf(key, today, place) }
        ListRow(
            zmanName(zmanimCardTitle(key)),
            detail = chosenText(shitos, key),
            value = at?.let { timeText(it, place.timeZone) },
            onClick = { model.pages.push(LuachPage.OfZman(key)) },
        )
    }
    Section(null) { ZmanChoice.DAILY.forEach { ZmanLine(it) } }
    Section(null) {
        ZmanChoice.OCCASIONAL.forEach { ZmanLine(it) }
        ListRow(
            stringResource(Res.string.chanukah_candles),
            detail = stringResource(remember(model.revision) { shitos.chanukah }.title),
            onClick = { model.pages.push(LuachPage.Card.CHANUKAH) },
        )
    }
    HelpRow(model, HelpTopic.ROUNDING)
}

/** What the zman with zmanim table [key] goes by: its shita, its minutes, or "Off". */
@Composable
private fun chosenText(
    shitos: ShitosKeeper,
    key: String,
): String =
    if (key == CalendarTime.CANDLE_LIGHTING.key) {
        howText(How.BeforeSunset(shitos.rules.candleLightingMinutes))
    } else {
        shitos.choice(key).chosen?.let { shitaText(it) } ?: onOff(false)
    }

/** Asks before a preset takes the place of the zmanim he [changed], and names them. */
@Composable
private fun askToReplace(
    model: LuachModel,
    changed: List<String>,
): (ZmanimPreset) -> Unit =
    askFirst(
        stringResource(Res.string.preset_replace_title),
        stringResource(Res.string.preset_replace),
        lines = { picked ->
            listOf(stringResource(Res.string.preset_replace_text, authorityText(picked.authority))) +
                changed.map { key -> dateLineText(zmanName(zmanimCardTitle(key)), chosenText(model.shitos, key)) }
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
        ZmanimCard(key, rules, emptyMap(), place, now, note = null, shitos::saveRules, onShitos = { _, _ -> })
        return
    }
    val choice = remember(key, model.revision) { shitos.choice(key) }
    val today = place.dateOf(now)
    val times = remember(key, place, today) { choice.times(choice.common + choice.others, today, place, shitos.clock) }
    // The one he comes with stays at the top while he picks, so that no row moves under his finger.
    val his = remember(key) { listOfNotNull(choice.chosen) }

    @Composable
    fun ShitaRow(shita: Shita) {
        val chosen = shita == choice.chosen
        val yours = if (chosen) stringResource(Res.string.zman_yours) else null
        ChoiceRow(
            shitaText(shita),
            chosen,
            onClick = { shitos.choose(choice, shita) },
            note = dateLineOrNull(listOfNotNull(yours, shitaNote(shita, times[shita], place))),
        )
    }

    @Composable
    fun Rows(rows: List<Shita>) =
        (rows - his.toSet()).sortedWith(compareBy(nullsLast()) { times[it] }).forEach { ShitaRow(it) }

    ChoiceSection {
        if (choice.canBeOff) {
            ChoiceRow(onOff(false), selected = choice.chosen == null, onClick = { shitos.choose(choice, null) })
        }
        his.forEach { ShitaRow(it) }
        Rows(choice.common)
        val more = (choice.others - his.toSet()).size
        if (more > 0) {
            FoldedRows(
                stringResource(Res.string.zman_all_shitos, "$more"),
                stringResource(Res.string.show),
                stringResource(Res.string.hide),
            ) { Rows(choice.others) }
        }
    }
}

/** When Chanukah candles are lit on a weekday, each choice with its time today. */
@Composable
internal fun ChanukahPage(
    model: LuachModel,
    place: Place,
    today: LocalDate,
) {
    val shitos = model.shitos
    val times = remember(model.revision, place, today) { shitos.clock.sunDay(today, place).times }
    Note(stringResource(Res.string.chanukah_lead))
    Choices(
        ChanukahLighting.entries,
        remember(model.revision) { shitos.chanukah },
        { stringResource(it.title) },
        note = { lighting -> lighting.on(times)?.let { timeText(it, place.timeZone) } },
        onPick = { shitos.chanukah = it },
    )
    HelpRow(model, HelpTopic.CHANUKAH)
}
