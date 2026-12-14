package app.fortyseah.ui.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.JustSaved
import app.fortyseah.ui.entry.ShailahPill
import app.fortyseah.ui.model.BedikahDay
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.status
import app.fortyseah.ui.parts.Chip
import app.fortyseah.ui.parts.ChipsBlock
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.SheetPage
import app.fortyseah.ui.parts.UndoBar
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.bedikah_after_sunset
import app.fortyseah.ui.res.bedikah_week
import app.fortyseah.ui.res.bedikah_week_day
import app.fortyseah.ui.res.entry_today
import app.fortyseah.ui.res.saved_line
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.slotName
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * One bedikah as a chip: open, checked off (filled, with its time), or held by a shailah about it. Today and the week
 * sheet both use it, so a tick looks the same wherever it is.
 */
@Composable
fun BedikahChip(
    tick: BedikahTick,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val name = slotName(tick.slot)
    Chip(
        text = tickValue(tick)?.let { stringResource(Res.string.saved_line, name, it) } ?: name,
        onClick = onClick,
        filled = tick.state == TickState.DONE,
        tint = color(p.status.shailah),
        onTint = color(p.status.onShailah),
        icon =
            when (tick.state) {
                TickState.OPEN -> LineIcon.OPEN
                TickState.DONE -> LineIcon.CHECK
                TickState.QUESTION -> LineIcon.QUESTION
            },
    )
}

/**
 * Where a tick stands, beside its name: the time it was checked off (with "after sunset" when the one before sunset
 * was checked off after it), "Shailah" while one holds it, else null.
 */
@Composable
fun tickValue(tick: BedikahTick): String? {
    val entry = tick.entry ?: return null
    return when (tick.state) {
        TickState.OPEN -> {
            null
        }

        TickState.DONE -> {
            val time = timeText(entry.at, entry.place.timeZone)
            if (tick.afterSunset) stringResource(Res.string.bedikah_after_sunset, time) else time
        }

        TickState.QUESTION -> {
            typeName(EntryType.SHAILAH)
        }
    }
}

/**
 * The week sheet (spec, "Check-off screens"): each day of the seven days so far with its bedikos, to fill in a
 * missed one or fix one, and on each day a Shailah chip to ask about one that is not clear.
 */
@Composable
fun BedikahWeekScreen(
    days: List<BedikahDay>,
    onTick: (LocalDate, BedikahTick) -> Unit,
    onAsk: (BedikahDay) -> Unit,
    onClose: () -> Unit,
    justSaved: JustSaved?,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        SheetPage(stringResource(Res.string.bedikah_week), onClose) {
            Section(null) {
                days.asReversed().forEach { day ->
                    // The days run up to today, which comes first.
                    val date = if (day.isToday) stringResource(Res.string.entry_today) else shortDateText(day.date)
                    ChipsBlock(
                        stringResource(Res.string.bedikah_week_day, day.number.toString(), date),
                        choices = false,
                    ) {
                        day.ticks.forEach { tick -> BedikahChip(tick) { onTick(day.date, tick) } }
                        // Not sure about one of the day's bedikos: a shailah about it.
                        ShailahPill(typeName(EntryType.SHAILAH), { onAsk(day) }, icon = LineIcon.QUESTION)
                    }
                }
            }
        }
        if (justSaved != null) UndoBar(justSaved, onUndo)
    }
}
