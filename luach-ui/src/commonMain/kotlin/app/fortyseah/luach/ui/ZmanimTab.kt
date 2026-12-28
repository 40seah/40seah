package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.FoldedRows
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.IconToggle
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.hide
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.luach.ui.res.show
import app.fortyseah.luach.ui.res.time_left_in
import app.fortyseah.luach.ui.res.zmanim_passed
import app.fortyseah.luach.ui.res.zmanim_time_left
import app.fortyseah.luach.ui.text.sunLine
import app.fortyseah.luach.ui.text.timeLeftText
import app.fortyseah.luach.ui.text.timeNote
import app.fortyseah.places.Place
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.DayPages
import app.fortyseah.zmanim.ui.GoToDay
import app.fortyseah.zmanim.ui.ZmanLine
import app.fortyseah.zmanim.ui.model.ZmanRow
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.hasPassed
import app.fortyseah.zmanim.ui.model.nextZman
import app.fortyseah.zmanim.ui.model.rowsNow
import app.fortyseah.zmanim.ui.model.timeLeft
import app.fortyseah.zmanim.ui.rememberDayPager
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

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
    DayPages(
        place,
        today,
        pager,
        model.revision,
        { model.zmanim(it, place) },
        strip = {
            IconToggle(LineIcon.TIMER, stringResource(Res.string.zmanim_time_left), timeLeft) { timeLeft = it }
            GoToDay(pager, today)
            val open = { model.pages.push(LuachPage.Card.PLACE) }
            IconAction(LineIcon.PIN, stringResource(Res.string.settings_place), open, filled = true)
        },
        modifier,
        remember(model.revision) { model.stripHint(LuachSetting.ZMANIM_STRIP_HINTED) },
    ) { day ->
        sunLine(day)?.let { Note(it) }
        Section(null) { if (day.date == today) TodaysRows(model, day, now, timeLeft) else DayRows(day, now, timeLeft) }
    }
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
            stringResource(Res.string.show),
            stringResource(Res.string.hide),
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
) = ZmanLine(row, day.place.timeZone, strong, value, mark, timeNote(row.at, day.date, day.place, day.sun))
