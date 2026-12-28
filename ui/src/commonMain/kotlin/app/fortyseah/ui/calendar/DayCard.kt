package app.fortyseah.ui.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import app.fortyseah.calendar.ui.DayFrame
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.FoldingRow
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.RowsCard
import app.fortyseah.design.parts.Section
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.Sizes
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.DayState
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.status
import app.fortyseah.ui.parts.RoundButton
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.bedikah_not_checked
import app.fortyseah.ui.res.day_bedikos
import app.fortyseah.ui.res.day_counts
import app.fortyseah.ui.res.day_entries
import app.fortyseah.ui.res.day_intervals
import app.fortyseah.ui.res.day_times
import app.fortyseah.ui.res.entry_mikvah_shailah_open
import app.fortyseah.ui.res.onah_sooner_here
import app.fortyseah.ui.res.times_approximate
import app.fortyseah.ui.res.why
import app.fortyseah.ui.text.answerState
import app.fortyseah.ui.text.onahName
import app.fortyseah.ui.text.onahReasons
import app.fortyseah.ui.text.onahTimes
import app.fortyseah.ui.text.slotName
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.textInPlace
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.today.tickValue
import app.fortyseah.zmanim.ui.ZmanRows
import app.fortyseah.zmanim.ui.model.keyRows
import app.fortyseah.zmanim.ui.place.placeLabel
import org.jetbrains.compose.resources.stringResource

/**
 * Opens at half height; pulling up shows the day's entries, times and counts. Swipe sideways for another day, down
 * to close.
 */
@Composable
fun DayCard(
    day: DayState,
    onMove: (Int) -> Unit,
    onPress: (Action) -> Unit,
    onClose: () -> Unit,
    onOpenEntry: (String) -> Unit = {},
    onTick: (BedikahTick) -> Unit = {},
) {
    BottomSheet(onClose) { DayCardContent(day, onMove, onPress, onOpenEntry, onTick) }
}

/** What the day card shows, apart from the sheet it opens in. */
@Composable
internal fun DayCardContent(
    day: DayState,
    onMove: (Int) -> Unit,
    onPress: (Action) -> Unit,
    onOpenEntry: (String) -> Unit,
    onTick: (BedikahTick) -> Unit = {},
) {
    DayFrame(
        day.calendarDay,
        onMove,
        status = day.status?.let { statusText(it, day.place) },
        button = {
            if (!day.isFuture) {
                val label = typeName(day.action.type)
                RoundButton(
                    action = day.action,
                    label = label,
                    ring = null,
                    onClick = { onPress(day.action) },
                    diameter = Sizes.SmallRoundButton,
                )
            }
        },
    ) {
        if (day.onahs.isNotEmpty()) {
            val why = stringResource(Res.string.why)
            RowsCard {
                // Keyed by the day too: a night onah that crosses midnight is on both days, and opens folded on each.
                day.onahs.forEach { onah ->
                    key(day.date, onah.start) {
                        FoldingRow(onahName(onah.onah), onahTimes(onah, day.place), why, onahReasons(onah))
                    }
                }
            }
        }
        if (day.onahs.any { it.startsSoonerHere }) Note(stringResource(Res.string.onah_sooner_here))
        day.preparation?.let { Note(statusText(it, day.place)) }
        if (day.mikvahHeld) Note(stringResource(Res.string.entry_mikvah_shailah_open))

        Column {
            if (day.entries.isNotEmpty()) {
                Section(stringResource(Res.string.day_entries)) {
                    day.entries.forEach { e ->
                        // Tapping an entry opens it to change or delete. A shailah says its answer, or that it waits.
                        val answered = e.type == EntryType.SHAILAH && e.shailahOutcome != ShailahOutcome.PENDING
                        ListRow(
                            typeName(e.type),
                            detail = if (answered || e.id in day.openShailahs) answerState(e.shailahOutcome) else null,
                            value =
                                if (e.type.hasTime) {
                                    textInPlace(timeText(e.at, e.place.timeZone), e.place)
                                } else {
                                    placeLabel(e.place)
                                },
                            onClick = { onOpenEntry(e.id) },
                        )
                    }
                }
            }
            if (day.bedikos.isNotEmpty()) {
                Section(stringResource(Res.string.day_bedikos)) {
                    day.bedikos.forEach { tick ->
                        ListRow(
                            slotName(tick.slot),
                            value = tickValue(tick) ?: stringResource(Res.string.bedikah_not_checked),
                            // One that may not begin yet cannot be checked off.
                            onClick = { onTick(tick) }.takeUnless { day.bedikosAhead && tick.state == TickState.OPEN },
                        )
                    }
                }
            }
            DayTimes(day)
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

/** The day's sunrise, sunset and nightfall in its place, and whether they are only approximate there. */
@Composable
internal fun DayTimes(day: DayState) {
    Section(textInPlace(stringResource(Res.string.day_times), day.place, current = day.place)) {
        ZmanRows(day.zmanim.keyRows(), day.place.timeZone)
    }
    if (day.zmanim.isApproximate || day.onahs.any { it.approximate }) Note(stringResource(Res.string.times_approximate))
}
