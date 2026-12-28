package app.fortyseah.zmanim.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fortyseah.design.parts.ActionRow
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.Stepper
import app.fortyseah.design.parts.ToggleRow
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.named
import app.fortyseah.design.text.onOff
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.title
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.DayZmanim
import app.fortyseah.zmanim.KosherZmanim
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.measure
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.model.TwilightValue
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.allStringResources
import app.fortyseah.zmanim.ui.res.shita_only_stricter
import app.fortyseah.zmanim.ui.res.twilight_degrees
import app.fortyseah.zmanim.ui.res.twilight_minutes
import app.fortyseah.zmanim.ui.res.zmanim_calendar_uses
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
import app.fortyseah.zmanim.ui.text.measureText
import app.fortyseah.zmanim.ui.text.minutesText
import app.fortyseah.zmanim.ui.text.shitaText
import app.fortyseah.zmanim.validOrNull
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The Zmanim settings page (ADR 0042): the times the calendar counts by, then the luach times. [onOpen] opens a
 * row's card by its zmanim table key; the app that hosts the page saves each change.
 */
@Composable
fun ZmanimSettingsPage(
    rules: TimeRules,
    shitos: Map<LuachZman, List<Shita>>,
    onOpen: (String) -> Unit,
    onShitos: (LuachZman, List<Shita>) -> Unit,
    onResetList: () -> Unit,
) {
    Section(stringResource(Res.string.zmanim_calendar_uses)) { CalendarTimeRows(rules, onOpen) }
    Note(stringResource(Res.string.zmanim_sea_level_note))
    Section(stringResource(Res.string.zmanim_on_page)) {
        LuachZman.entries.forEach { zman ->
            val on = shitos[zman].orEmpty()
            val only = zman.only
            if (only != null) {
                ToggleRow(stringResource(zman.title), on.isNotEmpty(), { checked ->
                    onShitos(zman, if (checked) listOf(only) else emptyList())
                })
            } else {
                ListRow(
                    stringResource(zman.title),
                    value = if (on.isEmpty()) onOff(false) else on.map { shitaText(it) }.joinToString(" · "),
                    onClick = { onOpen(ZmanimTable.key(zman)) },
                )
            }
        }
    }
    val reset =
        askFirst<Unit>(
            stringResource(Res.string.zmanim_reset_list_title),
            stringResource(Res.string.zmanim_reset_confirm),
            { listOf(stringResource(Res.string.zmanim_reset_list_text)) },
        ) { onResetList() }
    ActionRow(stringResource(Res.string.zmanim_reset_list)) { reset(Unit) }
}

/** A row for each time the calendar counts by, with its value; [onOpen] opens one by its key. */
@Composable
fun CalendarTimeRows(
    rules: TimeRules,
    onOpen: (String) -> Unit,
) {
    CalendarTime.entries.forEach { time ->
        ListRow(
            stringResource(time.title),
            value = measureText(time.measure(rules)),
            onClick = { onOpen(time.key) },
        )
    }
}

/** The title of the card that the row with zmanim table [key] opens; a key of no row throws. */
fun zmanimCardTitle(key: String): StringResource = CalendarTime.of(key)?.title ?: ZmanimTable.zmanOf(key).title

/**
 * The card of the row with zmanim table [key]: a calendar time's editor, with the time it gives at [place] and the
 * host's [note] on what follows, or a switch for each shita of a luach time, with its time today. Any other key throws.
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
    val today = place?.dateOf(now)
    when (CalendarTime.of(key)) {
        CalendarTime.NIGHTFALL -> {
            NightfallEditor(rules, onRules)
            TimeItGives(place, today, rules, Res.string.zmanim_tonight, Zman.NIGHTFALL) { it.nightfall }
        }

        CalendarTime.CANDLE_LIGHTING -> {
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
            TimeItGives(place, friday, rules, Res.string.zmanim_this_friday, Zman.CANDLE_LIGHTING) { it.candleLighting }
        }

        null -> {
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
    val t = TwilightValue.of(rules.nightfall)
    var refused by remember { mutableStateOf(false) }
    val set: (TwilightValue) -> Unit = { value ->
        val nightfall = validOrNull { value.toRule() }
        refused = nightfall == null
        nightfall?.let { onRules(rules.copy(nightfall = it)) }
    }
    Choices(
        listOf(false, true),
        t.degrees,
        { stringResource(if (it) Res.string.twilight_degrees else Res.string.twilight_minutes) },
    ) { if (it != t.degrees) set(t.switchUnit()) }
    Stepper(
        value = measureText(rules.nightfall.measure),
        canDown = true,
        canUp = true,
        onDown = { set(t.step(up = false)) },
        onUp = { set(t.step(up = true)) },
    )
    if (refused) Note(stringResource(Res.string.zmanim_out_of_range))
}

/** The [time] [rules] give [zman] on [date] at [place], as "[text]: 5:14 PM"; nothing without a place. */
@Composable
private fun TimeItGives(
    place: Place?,
    date: LocalDate?,
    rules: TimeRules,
    text: StringResource,
    zman: Zman,
    time: (DayZmanim) -> Instant?,
) {
    if (place == null || date == null) return
    val at = remember(rules, place, date) { time(KosherZmanim(rules).day(date, place)) } ?: return
    Note(stringResource(text, timeText(zman.rounded(at), place.timeZone)))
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
    Note(stringResource(Res.allStringResources.named(ZmanimTable.key(zman) + ".about")))
    Note(stringResource(Res.string.zmanim_choose_shitos))
    val on = shitos[zman].orEmpty()
    val times =
        remember(zman, place, today) {
            if (place == null || today == null) return@remember emptyMap()
            KosherZmanim().luach(today, place, mapOf(zman to zman.shitos)).associate { it.shita to it.at }
        }
    Section(null) {
        zman.shitos.forEach { shita ->
            ToggleRow(
                shitaText(shita),
                shita in on,
                { checked -> onShitos(zman, zman.shitos.filter { if (it == shita) checked else it in on }) },
                note =
                    listOfNotNull(
                        place?.let { p -> times[shita]?.let { timeText(it, p.timeZone) } },
                        if (shita.onlyStricter) stringResource(Res.string.shita_only_stricter) else null,
                    ).takeIf { it.isNotEmpty() }?.let { dateLineText(it) },
            )
        }
    }
}
