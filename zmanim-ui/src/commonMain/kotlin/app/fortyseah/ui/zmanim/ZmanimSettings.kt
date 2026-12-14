package app.fortyseah.ui.zmanim

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.DayZmanim
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.Shita
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.ZmanimTable
import app.fortyseah.engine.time.decodeTwilight
import app.fortyseah.engine.time.encodeTwilight
import app.fortyseah.engine.time.plusDays
import app.fortyseah.engine.time.validOrNull
import app.fortyseah.ui.model.TwilightValue
import app.fortyseah.ui.model.Zman
import app.fortyseah.ui.model.title
import app.fortyseah.ui.parts.Choices
import app.fortyseah.ui.parts.ConfirmDialog
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.Stepper
import app.fortyseah.ui.parts.ToggleRow
import app.fortyseah.ui.text.measureText
import app.fortyseah.ui.text.minutesText
import app.fortyseah.ui.text.named
import app.fortyseah.ui.text.onOff
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.twilightText
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.allStringResources
import app.fortyseah.zmanim.ui.res.twilight_degrees
import app.fortyseah.zmanim.ui.res.twilight_minutes
import app.fortyseah.zmanim.ui.res.zmanim_choose_shitos
import app.fortyseah.zmanim.ui.res.zmanim_on_page
import app.fortyseah.zmanim.ui.res.zmanim_out_of_range
import app.fortyseah.zmanim.ui.res.zmanim_reset_confirm
import app.fortyseah.zmanim.ui.res.zmanim_reset_list
import app.fortyseah.zmanim.ui.res.zmanim_reset_list_text
import app.fortyseah.zmanim.ui.res.zmanim_reset_list_title
import app.fortyseah.zmanim.ui.res.zmanim_sea_level_note
import app.fortyseah.zmanim.ui.res.zmanim_this_friday
import app.fortyseah.zmanim.ui.res.zmanim_tonight
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The Zmanim settings page (ADR 0040): the times the calendar counts by, under [calendarTitle], then the luach
 * times. [onOpen] opens a row's card by its zmanim table key; the app that hosts the page saves each change.
 */
@Composable
fun ZmanimSettingsPage(
    rules: TimeRules,
    shitos: Map<LuachZman, List<Shita>>,
    calendarTitle: String,
    onOpen: (String) -> Unit,
    onShitos: (LuachZman, List<Shita>) -> Unit,
    onResetList: () -> Unit,
) {
    Section(calendarTitle) { CalendarTimeRows(rules, onOpen) }
    Note(stringResource(Res.string.zmanim_sea_level_note))
    Section(stringResource(Res.string.zmanim_on_page)) {
        LuachZman.entries.forEach { zman ->
            val on = shitos[zman].orEmpty()
            val only = zman.shitos.singleOrNull()
            // One calculation is a switch here; more open a card with a switch for each.
            if (only != null) {
                ToggleRow(stringResource(zman.title), on.isNotEmpty(), { checked ->
                    onShitos(zman, if (checked) listOf(only) else emptyList())
                })
            } else {
                ListRow(
                    stringResource(zman.title),
                    value = if (on.isEmpty()) onOff(false) else on.map { shitaText(it) }.joinToString(),
                    onClick = { onOpen(ZmanimTable.key(zman)) },
                )
            }
        }
    }
    var confirming by remember { mutableStateOf(false) }
    Section(null) {
        ListRow(stringResource(Res.string.zmanim_reset_list), onClick = { confirming = true }, opens = false)
    }
    if (confirming) {
        ConfirmDialog(
            stringResource(Res.string.zmanim_reset_list_title),
            stringResource(Res.string.zmanim_reset_list_text),
            stringResource(Res.string.zmanim_reset_confirm),
        ) { reset ->
            confirming = false
            if (reset) onResetList()
        }
    }
}

/** A row for each time the calendar counts by, with its value; [onOpen] opens one by its key, or none can open. */
@Composable
fun CalendarTimeRows(
    rules: TimeRules,
    onOpen: ((String) -> Unit)?,
) {
    calendarTimeValues(rules).forEach { (key, value) ->
        ListRow(stringResource(zmanimCardTitle(key)), value = value, onClick = onOpen?.let { open -> { open(key) } })
    }
}

/** The calendar's times under [rules] as setting values, by zmanim table key: "72 minutes", "18 minutes". */
@Composable
fun calendarTimeValues(rules: TimeRules): Map<String, String> =
    mapOf(
        ZmanimTable.NIGHTFALL to twilightText(rules.nightfall),
        ZmanimTable.CANDLE_LIGHTING to minutesText(rules.candleLightingMinutes),
    )

/** The title of the card that the row with zmanim table [key] opens. */
fun zmanimCardTitle(key: String): StringResource =
    when (key) {
        ZmanimTable.NIGHTFALL -> Zman.NIGHTFALL.title
        ZmanimTable.CANDLE_LIGHTING -> Zman.CANDLE_LIGHTING.title
        else -> ZmanimTable.zmanOf(key).title
    }

/**
 * The card of the row with zmanim table [key]: a calendar time's editor, with the time it gives at [place] and the
 * host's [note] on what follows from it, or a switch for each shita of a luach time, with its time today.
 */
@Composable
fun ZmanimCard(
    key: String,
    rules: TimeRules,
    shitos: Map<LuachZman, List<Shita>>,
    place: Place?,
    now: Instant,
    note: String?,
    onRules: (TimeRules) -> Unit,
    onShitos: (LuachZman, List<Shita>) -> Unit,
) {
    val today = place?.let { now.toLocalDateTime(it.timeZone).date }
    when (key) {
        ZmanimTable.NIGHTFALL -> {
            NightfallEditor(rules, onRules)
            TimeItGives(place, today, rules, Res.string.zmanim_tonight) { it.nightfall }
        }

        ZmanimTable.CANDLE_LIGHTING -> {
            val minutes = rules.candleLightingMinutes
            val range = TimeRules.CANDLE_LIGHTING_MINUTES
            Stepper(
                value = minutesText(minutes),
                canDown = minutes > range.first,
                canUp = minutes < range.last,
                onDown = { onRules(rules.copy(candleLightingMinutes = minutes - 1)) },
                onUp = { onRules(rules.copy(candleLightingMinutes = minutes + 1)) },
            )
            val friday = today?.let { it.plusDays((DayOfWeek.FRIDAY.isoDayNumber - it.dayOfWeek.isoDayNumber).mod(7)) }
            TimeItGives(place, friday, rules, Res.string.zmanim_this_friday) { it.candleLighting }
        }

        else -> {
            ShitaSwitches(ZmanimTable.zmanOf(key), shitos, place, today, onShitos)
        }
    }
    note?.let { Note(it) }
}

/** Nightfall in minutes after sunset or degrees below the horizon; a value out of range is turned down and said so. */
@Composable
private fun NightfallEditor(
    rules: TimeRules,
    onRules: (TimeRules) -> Unit,
) {
    val t = TwilightValue.parse(encodeTwilight(rules.nightfall))
    var refused by remember { mutableStateOf(false) }
    val set: (TwilightValue) -> Unit = { value ->
        val nightfall = validOrNull { decodeTwilight(value.encode()) }
        refused = nightfall == null
        nightfall?.let { onRules(rules.copy(nightfall = it)) }
    }
    Choices(
        listOf(false, true),
        t.degrees,
        { stringResource(if (it) Res.string.twilight_degrees else Res.string.twilight_minutes) },
    ) { if (it != t.degrees) set(t.switchUnit()) }
    Stepper(
        value = twilightText(rules.nightfall),
        canDown = true,
        canUp = true,
        onDown = { set(t.step(up = false)) },
        onUp = { set(t.step(up = true)) },
    )
    if (refused) Note(stringResource(Res.string.zmanim_out_of_range))
}

/** The time [rules] give on [date] at [place], as "[text]: 5:14 PM"; nothing without a place. */
@Composable
private fun TimeItGives(
    place: Place?,
    date: LocalDate?,
    rules: TimeRules,
    text: StringResource,
    time: (DayZmanim) -> Instant?,
) {
    if (place == null || date == null) return
    val at = remember(rules, place, date) { time(KosherZmanim(rules).day(date, place)) } ?: return
    Note(stringResource(text, timeText(at, place.timeZone)))
}

/** A switch for each shita of [zman], each with its time today at [place]; any number can be on. */
@Composable
private fun ShitaSwitches(
    zman: LuachZman,
    shitos: Map<LuachZman, List<Shita>>,
    place: Place?,
    today: LocalDate?,
    onShitos: (LuachZman, List<Shita>) -> Unit,
) {
    Note(stringResource(Res.allStringResources.named("zman_about_${zman.key}")))
    Note(stringResource(Res.string.zmanim_choose_shitos))
    val on = shitos[zman].orEmpty()
    val times =
        remember(place, today) {
            if (place == null || today == null) return@remember emptyMap()
            KosherZmanim().luach(today, place, mapOf(zman to zman.shitos)).associate { it.shita to it.at }
        }
    Section(null) {
        zman.shitos.forEach { shita ->
            ToggleRow(
                shitaText(shita),
                shita in on,
                { checked -> onShitos(zman, zman.shitos.filter { if (it == shita) checked else it in on }) },
                note = place?.let { p -> times[shita]?.let { timeText(it, p.timeZone) } },
            )
        }
    }
}

/** A shita's label, how it is measured: "16.1°" or "72 minutes". */
@Composable
private fun shitaText(shita: Shita): String = shita.measure?.let { measureText(it) }.orEmpty()
