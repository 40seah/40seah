package app.fortyseah.luach.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import app.fortyseah.calendar.ui.res.day_next
import app.fortyseah.calendar.ui.res.day_previous
import app.fortyseah.design.parts.BesideOrUnder
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.ChipsFlow
import app.fortyseah.design.parts.FoldedRows
import app.fortyseah.design.parts.HomePager
import app.fortyseah.design.parts.HomePagerState
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.IconToggle
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.OnOneLine
import app.fortyseah.design.parts.PageTitle
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.pageSides
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.passed_hide
import app.fortyseah.luach.ui.res.passed_show
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.luach.ui.res.time_left_in
import app.fortyseah.luach.ui.res.zmanim_passed
import app.fortyseah.luach.ui.res.zmanim_time_left
import app.fortyseah.luach.ui.res.zmanim_tomorrow
import app.fortyseah.luach.ui.text.noTimeText
import app.fortyseah.luach.ui.text.sunLine
import app.fortyseah.luach.ui.text.timeLeftText
import app.fortyseah.places.Place
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.DayHeading
import app.fortyseah.zmanim.ui.GoToDay
import app.fortyseah.zmanim.ui.ZmanLine
import app.fortyseah.zmanim.ui.model.ZmanRow
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.hasPassed
import app.fortyseah.zmanim.ui.model.nextZman
import app.fortyseah.zmanim.ui.model.rowsNow
import app.fortyseah.zmanim.ui.model.timeLeft
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.rememberDayPager
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.design.res.Res as DesignRes

/** The Zmanim tab: a page a day of all its times at [place], by the clock or by the time left until each. */
@Composable
internal fun ZmanimTab(
    model: LuachModel,
    place: Place,
    now: Instant,
    modifier: Modifier,
) {
    val today = place.dateOf(now)
    // A new day opens on its own page.
    val pager = rememberDayPager(place.timeZone to today)
    var timeLeft by rememberSaveable { mutableStateOf(false) }

    @Composable
    fun Head() {
        BesideOrUnder(
            Modifier.fillMaxWidth(),
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.Small)) {
                    IconToggle(LineIcon.TIMER, stringResource(Res.string.zmanim_time_left), timeLeft) { timeLeft = it }
                    GoToDay(pager, today)
                    val open = { model.pages.push(LuachPage.Card.PLACE) }
                    IconAction(LineIcon.PIN, stringResource(Res.string.settings_place), open, filled = true)
                }
            },
        ) { PageTitle(placeName(place), OnOneLine) }
        DaySwitch(pager)
    }
    BoxWithConstraints(modifier) {
        // On a phone on its side the times need the room, and the head scrolls away with them.
        val pinned = maxHeight >= Sizes.PinnedHeadRoom * LocalDensity.current.fontScale
        Column {
            if (pinned) Column(Modifier.pageSides()) { Head() }
            HomePager(pager, Modifier.weight(1f).fillMaxWidth()) { offset ->
                val date = today.plusDays(offset)
                val day = remember(date, place, model.revision) { model.zmanim(date, place) }
                Column(Modifier.scrollingPage()) {
                    if (!pinned) Head()
                    DayHeading(day, today, toToday = null)
                    sunLine(day.sun)?.let { Note(it) }
                    Section(null) {
                        if (offset ==
                            0
                        ) {
                            TodaysRows(model, day, now, timeLeft)
                        } else {
                            DayRows(day, now, timeLeft)
                        }
                    }
                }
            }
        }
    }
}

/** Today or tomorrow in one tap, and a day back or on beside them. */
@Composable
private fun DaySwitch(pager: HomePagerState) =
    Row(
        Modifier.fillMaxWidth().padding(bottom = Space.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(
            LineIcon.PREVIOUS,
            stringResource(CalendarRes.string.day_previous),
            { pager.step(-1) },
            filled = true,
        )
        ChipsFlow(Modifier.weight(1f), centered = true) {
            listOf(DesignRes.string.tab_today, Res.string.zmanim_tomorrow).forEachIndexed { offset, name ->
                Chip(stringResource(name), { pager.go(offset) }, selected = pager.shown == offset)
            }
        }
        IconAction(
            LineIcon.FORWARD,
            stringResource(CalendarRes.string.day_next),
            { pager.step(1) },
            filled = true,
        )
    }

/** The rows of [today]'s page at [now]: those that passed are folded into one, and the next is marked. */
@Composable
private fun TodaysRows(
    model: LuachModel,
    today: ZmanimDay,
    now: Instant,
    timeLeft: Boolean,
) {
    val (yesterday, tomorrow) =
        remember(today) { listOf(-1, 1).map { model.zmanim(today.date.plusDays(it), today.place) } }
    val (passed, ahead) = rowsNow(now, yesterday, today, tomorrow).partition { it.hasPassed(now) }
    if (passed.isNotEmpty()) {
        FoldedRows(
            stringResource(Res.string.zmanim_passed, passed.size.toString()),
            stringResource(Res.string.passed_show),
            stringResource(Res.string.passed_hide),
        ) { passed.forEach { DayRow(today, it) } }
    }
    DayRows(today, now, timeLeft, ahead, nextZman(ahead, now))
}

/** [rows] of [day] by the clock or by the [timeLeft] until each; the [next] says both. */
@Composable
private fun DayRows(
    day: ZmanimDay,
    now: Instant,
    timeLeft: Boolean,
    rows: List<ZmanRow> = day.rows,
    next: ZmanRow? = null,
) = rows.forEach { row ->
    val left = row.timeLeft(now)?.let { timeLeftText(it) }
    val mark =
        when {
            left == null || row != next -> null
            timeLeft -> row.at?.let { timeText(it, day.place.timeZone) }
            else -> stringResource(Res.string.time_left_in, left)
        }
    DayRow(day, row, strong = row == next, value = left.takeIf { timeLeft }, mark = mark)
}

/** One [row] of [day], which says why where it has no time, and names the date of a time that is not on the day's own. */
@Composable
internal fun DayRow(
    day: ZmanimDay,
    row: ZmanRow,
    strong: Boolean = false,
    value: String? = null,
    mark: String? = null,
) {
    val date = row.at?.let(day.place::dateOf)
    ZmanLine(
        row,
        day.place.timeZone,
        strong,
        value,
        mark,
        note = if (date == null) noTimeText(day.sun) else date.takeIf { it != day.date }?.let { shortDateText(it) },
    )
}
