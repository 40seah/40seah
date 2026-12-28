package app.fortyseah.luach.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.fortyseah.calendar.ui.res.day_next
import app.fortyseah.calendar.ui.res.day_previous
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.FoldedRows
import app.fortyseah.design.parts.GoToDate
import app.fortyseah.design.parts.HomePager
import app.fortyseah.design.parts.HomePagerState
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.IconToggle
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PageTitle
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.pageSides
import app.fortyseah.design.parts.rememberHomePager
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.Space
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.passed_hide
import app.fortyseah.luach.ui.res.passed_show
import app.fortyseah.luach.ui.res.time_left_in
import app.fortyseah.luach.ui.res.zmanim_passed
import app.fortyseah.luach.ui.res.zmanim_time_left
import app.fortyseah.luach.ui.res.zmanim_tomorrow
import app.fortyseah.luach.ui.text.noTimeText
import app.fortyseah.luach.ui.text.sunLine
import app.fortyseah.luach.ui.text.timeLeftText
import app.fortyseah.places.Place
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.DAYS_EACH_WAY
import app.fortyseah.zmanim.ui.DayHeading
import app.fortyseah.zmanim.ui.ZmanLine
import app.fortyseah.zmanim.ui.model.ZmanRow
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.hasPassed
import app.fortyseah.zmanim.ui.model.nextZman
import app.fortyseah.zmanim.ui.model.timeLeft
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.res.change_location
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The Zmanim tab: a page a day of all its times at [place], by the clock or by the time left until each. */
@Composable
internal fun ZmanimTab(
    model: LuachModel,
    place: Place,
    now: Instant,
    modifier: Modifier,
) {
    val today = place.dateOf(now)
    val pager = key(place.timeZone) { rememberHomePager(0, DAYS_EACH_WAY) }
    var timeLeft by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        // The icons go under a place whose name leaves them no room.
        FlowRow(
            Modifier.fillMaxWidth().pageSides(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            PageTitle(placeName(place))
            Row {
                IconToggle(LineIcon.TIMER, stringResource(Res.string.zmanim_time_left), timeLeft) { timeLeft = it }
                GoToDate(
                    { today.plusDays(pager.shown) },
                    { today.plusDays(pager.shown).let { it..it } },
                    { today.plusDays(-DAYS_EACH_WAY)..today.plusDays(DAYS_EACH_WAY) },
                ) { pager.go(today.daysUntil(it)) }
                IconAction(
                    LineIcon.PIN,
                    stringResource(ZmanimRes.string.change_location),
                    { model.pages.push(LuachPage.Card.PLACE) },
                )
            }
        }
        DaySwitch(pager)
        HomePager(pager, Modifier.weight(1f).fillMaxWidth()) { offset ->
            val date = today.plusDays(offset)
            val day = remember(date, place, model.revision) { model.zmanim(date, place) }
            Column(Modifier.scrollingPage()) {
                DayHeading(day, today, toToday = null)
                sunLine(day.sun)?.let { Note(it) }
                Section(null) { DayRows(day, now, folds = offset == 0, timeLeft) }
            }
        }
    }
}

/** Today or tomorrow in one tap, and a day back or on beside them. */
@Composable
private fun DaySwitch(pager: HomePagerState) =
    Row(
        Modifier.fillMaxWidth().pageSides().padding(bottom = Space.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(
            LineIcon.PREVIOUS,
            stringResource(CalendarRes.string.day_previous),
            { pager.go(pager.shown - 1) },
            filled = true,
        )
        // Under each other where larger letters leave no room beside each other.
        FlowRow(
            Modifier.weight(1f).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Space.Small, Alignment.CenterHorizontally),
        ) {
            listOf(DesignRes.string.tab_today, Res.string.zmanim_tomorrow).forEachIndexed { offset, name ->
                Chip(stringResource(name), { pager.go(offset) }, selected = pager.shown == offset)
            }
        }
        IconAction(
            LineIcon.FORWARD,
            stringResource(CalendarRes.string.day_next),
            { pager.go(pager.shown + 1) },
            filled = true,
        )
    }

/** The rows of [day]: on the page of today those that [now] is past are folded into one, and the next is marked. */
@Composable
private fun DayRows(
    day: ZmanimDay,
    now: Instant,
    folds: Boolean,
    timeLeft: Boolean,
) {
    val (passed, ahead) = day.rows.partition { folds && it.hasPassed(now) }
    if (passed.isNotEmpty()) {
        FoldedRows(
            stringResource(Res.string.zmanim_passed, passed.size.toString()),
            stringResource(Res.string.passed_show),
            stringResource(Res.string.passed_hide),
        ) { passed.forEach { DayRow(day, it) } }
    }
    val next = if (folds) nextZman(ahead, now) else null
    ahead.forEach { row ->
        val left = row.timeLeft(now)?.let { timeLeftText(it) }
        // The next one says both: the time, and how long until it.
        val mark =
            left?.takeIf { row == next }?.let {
                if (timeLeft) {
                    timeText(
                        checkNotNull(row.at),
                        day.place.timeZone,
                    )
                } else {
                    stringResource(Res.string.time_left_in, it)
                }
            }
        DayRow(day, row, strong = row == next, value = left.takeIf { timeLeft }, mark = mark)
    }
}

/** One [row] of [day], which says why where it has no time, and names the date of a shkiah that comes after 12 AM. */
@Composable
internal fun DayRow(
    day: ZmanimDay,
    row: ZmanRow,
    strong: Boolean = false,
    value: String? = null,
    mark: String? = null,
) = ZmanLine(
    row,
    day.place.timeZone,
    strong,
    value,
    mark,
    note = if (row.at == null) noTimeText(day.sun) else lateShkiah(day, row)?.let { shortDateText(it) },
)

/** The date of [day]'s shkiah when that is no longer the day's own. */
private fun lateShkiah(
    day: ZmanimDay,
    row: ZmanRow,
): LocalDate? =
    row.at
        ?.takeIf { row.title == Zman.SUNSET.title }
        ?.let(day.place::dateOf)
        ?.takeIf { it != day.date }
