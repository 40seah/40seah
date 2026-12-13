package app.fortyseah.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.DayState
import app.fortyseah.ui.entry.ShailahPill
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.OnahDetail
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.WhyLine
import app.fortyseah.ui.model.keyRows
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.bedikah_not_checked
import app.fortyseah.ui.res.day_bedikos
import app.fortyseah.ui.res.day_counts
import app.fortyseah.ui.res.day_entries
import app.fortyseah.ui.res.day_intervals
import app.fortyseah.ui.res.day_next
import app.fortyseah.ui.res.day_previous
import app.fortyseah.ui.res.day_times
import app.fortyseah.ui.res.entry_mikvah_shailah_open
import app.fortyseah.ui.res.open_shailah
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.res.shailah_pill
import app.fortyseah.ui.res.status_onah_times
import app.fortyseah.ui.res.times_approximate
import app.fortyseah.ui.res.weekday_time
import app.fortyseah.ui.res.why
import app.fortyseah.ui.res.why_earlier_entry
import app.fortyseah.ui.res.why_haflagah
import app.fortyseah.ui.res.why_haflagah_onahs
import app.fortyseah.ui.res.why_kavua
import app.fortyseah.ui.res.why_kavua_date
import app.fortyseah.ui.res.why_kavua_interval
import app.fortyseah.ui.res.why_onah_beinonis
import app.fortyseah.ui.res.why_onah_beinonis_date
import app.fortyseah.ui.res.why_or_zarua
import app.fortyseah.ui.res.why_yom_hachodesh
import app.fortyseah.ui.res.why_yom_hachodesh_carried
import app.fortyseah.ui.res.why_yom_hachodesh_moved
import app.fortyseah.ui.text.answerState
import app.fortyseah.ui.text.dayTitleText
import app.fortyseah.ui.text.kavuaText
import app.fortyseah.ui.text.onahName
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.shortWeekdayText
import app.fortyseah.ui.text.slotName
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.theme.layoutIsRtl
import app.fortyseah.ui.theme.swipeToMove
import app.fortyseah.ui.today.RoundButton
import app.fortyseah.ui.today.tickValue
import app.fortyseah.ui.zmanim.ZmanRows
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The day card: opens at half height over the calendar with the date, one status line, any onahs with exact
 * times and the small round button (hidden on future days). Pulling up shows the day's entries, its times, and
 * the day count with recent intervals. Swiping sideways moves a day; swiping down closes it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayCard(
    day: DayState,
    onMove: (Int) -> Unit,
    onPress: (Action) -> Unit,
    onClose: () -> Unit,
    onOpenEntry: (String) -> Unit = {},
    onOpenShailah: (String) -> Unit = {},
    onTick: (BedikahTick) -> Unit = {},
) {
    val p = LocalPalette.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheet, containerColor = color(p.background)) {
        DayCardContent(day, onMove, onPress, onOpenEntry, onOpenShailah, onTick)
    }
}

/** What the day card shows, apart from the sheet it opens in. */
@Composable
internal fun DayCardContent(
    day: DayState,
    onMove: (Int) -> Unit,
    onPress: (Action) -> Unit,
    onOpenEntry: (String) -> Unit,
    onOpenShailah: (String) -> Unit,
    onTick: (BedikahTick) -> Unit = {},
) {
    val p = LocalPalette.current
    val rtl = layoutIsRtl()
    val previous = stringResource(Res.string.day_previous)
    val next = stringResource(Res.string.day_next)
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .swipeToMove(day.date, rtl, onMove)
            .semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(previous) {
                            onMove(-1)
                            true
                        },
                        CustomAccessibilityAction(next) {
                            onMove(1)
                            true
                        },
                    )
            }.padding(start = Space.Large, end = Space.Large, bottom = Space.End),
        verticalArrangement = Arrangement.spacedBy(Space.Large),
    ) {
        val tz = day.place.timeZone
        Row(Modifier.padding(horizontal = Space.Tight), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Tight)) {
                Text(
                    dayTitleText(day.date, day.hebrewDate),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() },
                )
                // A day with a shailah, open or answered, shows it in place of the detail line.
                val shailahs = day.entries.filter { it.type == EntryType.SHAILAH }
                if (shailahs.isNotEmpty()) {
                    shailahs.forEach { s ->
                        ShailahPill(
                            stringResource(
                                Res.string.shailah_pill,
                                timeText(s.at, s.place.timeZone),
                                answerState(s.shailahOutcome),
                            ),
                            filled = false,
                            onClick = { onOpenShailah(s.id) },
                        )
                    }
                } else {
                    day.status?.let {
                        Text(
                            statusText(it, tz),
                            style = MaterialTheme.typography.bodySmall,
                            color = color(p.textMuted),
                        )
                    }
                }
            }
            if (!day.isFuture) {
                val label = typeName(day.action.type)
                RoundButton(
                    action = day.action,
                    label = label,
                    description =
                        if (day.action == Action.SHAILAH) {
                            stringResource(Res.string.open_shailah)
                        } else {
                            stringResource(Res.string.record_action, label)
                        },
                    ring = null,
                    onClick = { onPress(day.action) },
                    diameter = Sizes.SmallRoundButton,
                )
            }
        }
        if (day.onahs.isNotEmpty()) RowsCard { day.onahs.forEach { OnahRow(it, tz) } }
        day.preparation?.let { Note(statusText(it, tz)) }
        if (day.mikvahHeld) Note(stringResource(Res.string.entry_mikvah_shailah_open))

        Column {
            if (day.entries.isNotEmpty()) {
                Section(stringResource(Res.string.day_entries)) {
                    day.entries.forEach { e ->
                        // Tapping an entry opens it to change or delete.
                        ListRow(
                            typeName(e.type),
                            value = timeText(e.at, e.place.timeZone),
                            onClick = { onOpenEntry(e.id) },
                        )
                    }
                }
            }
            if (day.bedikos.isNotEmpty()) {
                Section(stringResource(Res.string.day_bedikos)) {
                    day.bedikos.forEach { tick ->
                        ListRow(
                            slotName(tick.slot, day.bedikosPerDay),
                            value = tickValue(tick) ?: stringResource(Res.string.bedikah_not_checked),
                            // A day ahead cannot be checked off yet.
                            onClick = { onTick(tick) }.takeUnless { day.isFuture && tick.state == TickState.OPEN },
                        )
                    }
                }
            }
            Section(stringResource(Res.string.day_times)) {
                ZmanRows(day.zmanim.keyRows(), tz)
            }
            if (day.zmanim.isApproximate) Note(stringResource(Res.string.times_approximate))
            day.counts?.let { c ->
                Section(null) {
                    ListRow(
                        title =
                            stringResource(
                                Res.string.day_counts,
                                c.sinceSighting.toString(),
                                shortDateText(c.sightingDate),
                            ),
                        detail =
                            c.intervals
                                .takeIf { it.isNotEmpty() }
                                ?.let { stringResource(Res.string.day_intervals, it.joinToString(", ")) },
                    )
                }
            }
        }
    }
}

/** An onah with its exact times; tapping "Why" shows every reason for it. */
@Composable
private fun OnahRow(
    onah: OnahDetail,
    tz: TimeZone,
) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.Row)
            .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.why)) { open = !open }
            .padding(horizontal = Space.Large, vertical = Space.Medium),
        verticalArrangement = Arrangement.spacedBy(Space.Tight),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                onahName(onah.onah),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                modifier = Modifier.weight(1f),
            )
            Text(stringResource(Res.string.why), style = MaterialTheme.typography.labelLarge, color = color(p.mikvah))
        }
        Text(
            stringResource(Res.string.status_onah_times, onahTime(onah.start, onah, tz), onahTime(onah.end, onah, tz)),
            style = MaterialTheme.typography.bodySmall,
            color = color(p.textMuted),
        )
        if (open) {
            onah.why.forEach { Text(whyText(it), style = MaterialTheme.typography.bodySmall) }
            if (onah.approximate) {
                Text(
                    stringResource(Res.string.times_approximate),
                    style = MaterialTheme.typography.bodySmall,
                    color = color(p.textMuted),
                )
            }
        }
    }
}

/**
 * One end of an onah. A night onah crosses midnight, so both ends carry their weekday ("Thu 4:29 PM to
 * Fri 7:16 AM"); otherwise last night's onah and tonight's would read the same on the day card.
 */
@Composable
private fun onahTime(
    at: Instant,
    onah: OnahDetail,
    tz: TimeZone,
): String {
    val crossesMidnight = onah.start.toLocalDateTime(tz).date != onah.end.toLocalDateTime(tz).date
    if (!crossesMidnight) return timeText(at, tz)
    return stringResource(Res.string.weekday_time, shortWeekdayText(at.toLocalDateTime(tz).dayOfWeek), timeText(at, tz))
}

@Composable
private fun date(d: LocalDate?): String = d?.let { shortDateText(it) } ?: stringResource(Res.string.why_earlier_entry)

@Composable
private fun whyText(line: WhyLine): String =
    when (line) {
        is WhyLine.OnahBeinonis -> {
            if (line.onDate) {
                stringResource(Res.string.why_onah_beinonis_date, date(line.from))
            } else {
                stringResource(Res.string.why_onah_beinonis, line.day.toString(), date(line.from))
            }
        }

        is WhyLine.Haflagah -> {
            stringResource(
                if (line.inOnahs) Res.string.why_haflagah_onahs else Res.string.why_haflagah,
                line.days.toString(),
                date(line.from),
            )
        }

        is WhyLine.YomHachodesh -> {
            stringResource(
                when {
                    line.carried -> Res.string.why_yom_hachodesh_carried
                    line.moved -> Res.string.why_yom_hachodesh_moved
                    else -> Res.string.why_yom_hachodesh
                },
                date(line.from),
            )
        }

        is WhyLine.Kavua -> {
            stringResource(Res.string.why_kavua, kavuaText(line.pattern))
        }

        is WhyLine.KavuaInterval -> {
            stringResource(Res.string.why_kavua_interval, line.days.toString(), line.times.toString())
        }

        is WhyLine.KavuaDate -> {
            stringResource(Res.string.why_kavua_date, line.dayOfMonth.toString(), line.times.toString())
        }

        is WhyLine.OrZarua -> {
            stringResource(Res.string.why_or_zarua, whyText(line.of))
        }
    }
