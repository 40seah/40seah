package app.fortyseah.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.time.Onah
import app.fortyseah.ui.DayState
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.OnahDetail
import app.fortyseah.ui.model.WhyLine
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.day_counts
import app.fortyseah.ui.res.day_entries
import app.fortyseah.ui.res.day_intervals
import app.fortyseah.ui.res.day_next
import app.fortyseah.ui.res.day_previous
import app.fortyseah.ui.res.day_times
import app.fortyseah.ui.res.day_title
import app.fortyseah.ui.res.open_shailah
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.res.record_answer
import app.fortyseah.ui.res.shailah_pill
import app.fortyseah.ui.res.status_day_onah
import app.fortyseah.ui.res.status_night_onah
import app.fortyseah.ui.res.status_onah_times
import app.fortyseah.ui.res.times_approximate
import app.fortyseah.ui.res.weekday_time
import app.fortyseah.ui.res.weekdays_short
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
import app.fortyseah.ui.res.zman_nightfall
import app.fortyseah.ui.res.zman_sunrise
import app.fortyseah.ui.res.zman_sunset
import app.fortyseah.ui.text.answerState
import app.fortyseah.ui.text.hebrewDateText
import app.fortyseah.ui.text.kavuaText
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.today.RoundButton
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringArrayResource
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
) {
    val p = LocalPalette.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val previous = stringResource(Res.string.day_previous)
    val next = stringResource(Res.string.day_next)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheet, containerColor = color(p.surface)) {
        var drag by remember { mutableStateOf(0f) }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .pointerInput(day.date, rtl) {
                    val threshold = 72.dp.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = { drag = 0f },
                        onDragEnd = {
                            // A swipe toward the start of the line goes forward, as a page turns.
                            val forward = if (rtl) drag > threshold else drag < -threshold
                            val back = if (rtl) drag < -threshold else drag > threshold
                            if (forward) {
                                onMove(1)
                            } else if (back) {
                                onMove(-1)
                            }
                        },
                    ) { _, amount -> drag += amount }
                }.semantics {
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
                }.padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val tz = day.place.timeZone
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(Res.string.day_title, shortDateText(day.date), hebrewDateText(day.hebrewDate)),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    // A day with a shailah, open or answered, shows it in place of the detail line.
                    val shailahs = day.entries.filter { it.type == EntryType.SHAILAH }
                    if (shailahs.isNotEmpty()) {
                        shailahs.forEach { ShailahPill(it) { onOpenShailah(it.id) } }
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
                        diameter = 72.dp,
                    )
                }
            }
            day.onahs.forEach { OnahRow(it, tz) }

            Spacer(Modifier.height(8.dp))
            if (day.entries.isNotEmpty()) {
                Section(stringResource(Res.string.day_entries)) {
                    day.entries.forEach { e ->
                        // Tapping an entry opens it to change or delete.
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) { onOpenEntry(e.id) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                typeName(e.type),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Text(timeText(e.at, e.place.timeZone), style = MaterialTheme.typography.bodyLarge)
                        }
                        if (e.type == EntryType.SHAILAH) {
                            TextButton(onClick = { onOpenShailah(e.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(stringResource(Res.string.record_answer), color = color(p.mikvah))
                            }
                        }
                    }
                }
            }
            Section(stringResource(Res.string.day_times)) {
                ZmanRow(stringResource(Res.string.zman_sunrise), timeText(day.zmanim.sunrise, tz))
                ZmanRow(stringResource(Res.string.zman_sunset), timeText(day.zmanim.sunset, tz))
                ZmanRow(stringResource(Res.string.zman_nightfall), timeText(day.zmanim.nightfall, tz))
                if (day.zmanim.isApproximate) {
                    Text(
                        stringResource(Res.string.times_approximate),
                        style = MaterialTheme.typography.bodySmall,
                        color = color(p.textMuted),
                    )
                }
            }
            day.counts?.let { c ->
                Section(null) {
                    Text(
                        stringResource(
                            Res.string.day_counts,
                            c.sinceSighting.toString(),
                            shortDateText(c.sightingDate),
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (c.intervals.isNotEmpty()) {
                        Text(
                            stringResource(Res.string.day_intervals, c.intervals.joinToString(", ")),
                            style = MaterialTheme.typography.bodySmall,
                            color = color(p.textMuted),
                        )
                    }
                }
            }
        }
    }
}

/** "Shailah · 9:05 AM · pending": a small slate pill that opens the shailah's card. */
@Composable
private fun ShailahPill(
    shailah: StoredEntry,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Surface(
        color = color(p.surface),
        contentColor = color(p.shailah),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, color(p.shailah)),
        modifier = Modifier.heightIn(min = 48.dp).padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp)),
        onClick = onClick,
    ) {
        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
            Text(
                stringResource(
                    Res.string.shailah_pill,
                    timeText(shailah.at, shailah.place.timeZone),
                    answerState(shailah.shailahOutcome),
                ),
                style = MaterialTheme.typography.labelMedium,
            )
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
        Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(
                    when (onah.onah) {
                        Onah.NIGHT -> Res.string.status_night_onah
                        Onah.DAY -> Res.string.status_day_onah
                    },
                ),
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
    val weekday = stringArrayResource(Res.array.weekdays_short)[at.toLocalDateTime(tz).dayOfWeek.isoDayNumber - 1]
    return stringResource(Res.string.weekday_time, weekday, timeText(at, tz))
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

@Composable
private fun Section(
    title: String?,
    content: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    HorizontalDivider(color = color(p.surfaceMuted))
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = color(p.textMuted))
        }
        content()
    }
}

@Composable
private fun ZmanRow(
    label: String,
    time: String,
) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(time, style = MaterialTheme.typography.bodyLarge)
    }
}
