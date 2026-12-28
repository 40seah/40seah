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
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.luach.ui.res.zmanim_passed
import app.fortyseah.luach.ui.res.zmanim_time_left
import app.fortyseah.luach.ui.text.openText
import app.fortyseah.luach.ui.text.sunLine
import app.fortyseah.places.Place
import app.fortyseah.zmanim.OpenShita
import app.fortyseah.zmanim.ZmanState
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.DayPages
import app.fortyseah.zmanim.ui.GoToDay
import app.fortyseah.zmanim.ui.ZmanLine
import app.fortyseah.zmanim.ui.model.ZmanRow
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.rowsNow
import app.fortyseah.zmanim.ui.model.timeLeft
import app.fortyseah.zmanim.ui.rememberDayPager
import app.fortyseah.zmanim.ui.res.hide
import app.fortyseah.zmanim.ui.res.show
import app.fortyseah.zmanim.ui.text.awayText
import app.fortyseah.zmanim.ui.text.durationText
import app.fortyseah.zmanim.ui.text.leftText
import app.fortyseah.zmanim.ui.text.timeNote
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The Zmanim tab: a page a day of all its times at [place], today's by the clock or by the time left until each. */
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
            // The time left is today's alone.
            if (pager.shown == 0) {
                IconToggle(LineIcon.TIMER, stringResource(Res.string.zmanim_time_left), timeLeft) { timeLeft = it }
            }
            GoToDay(pager, today)
            val open = { model.pages.push(LuachPage.Card.PLACE) }
            IconAction(LineIcon.PIN, stringResource(Res.string.settings_place), open, filled = true)
        },
        modifier,
        model.rememberHint(LuachSetting.ZMANIM_STRIP_HINTED),
    ) { day ->
        sunLine(day)?.let { Note(it) }
        Section(null) {
            if (day.date == today) {
                TodaysRows(model, day, now, timeLeft)
            } else {
                day.rows.forEach { DayRow(day, it, onClick = model.opens(it, day)) }
            }
        }
    }
}

/** Opens the sheet of [row]'s zman on [day]; null for a row that is no zman. */
private fun LuachModel.opens(
    row: ZmanRow,
    day: ZmanimDay,
): (() -> Unit)? = row.zman?.let { { openZman = it to day.date } }

/**
 * The rows of [today]'s page at [now], by the clock or by the [timeLeft] until each: those that passed are folded into
 * one, and the next says both.
 */
@Composable
private fun TodaysRows(
    model: LuachModel,
    today: ZmanimDay,
    now: Instant,
    timeLeft: Boolean,
) {
    val (yesterday, tomorrow) =
        remember(today) { listOf(-1, 1).map { model.zmanim(today.date.plusDays(it), today.place) } }
    val facts = remember(today, now) { model.zmanFacts(today.place, now) }

    // A row of last night's or of tomorrow's is of its own day.
    fun dayOf(row: ZmanRow) = listOf(today, yesterday, tomorrow).first { row in it.rows }

    fun factOf(row: ZmanRow) = row.zman?.let { facts(it, dayOf(row).date) }

    // A last time that is over by his shita alone has not passed yet, as on Today.
    fun openUntil(row: ZmanRow) = factOf(row)?.openUntil ?: row.at?.takeIf { it > now }
    val (ahead, passed) = rowsNow(now, yesterday, today, tomorrow).partition { it.at == null || openUntil(it) != null }

    fun opens(row: ZmanRow) = model.opens(row, dayOf(row))
    if (passed.isNotEmpty()) {
        FoldedRows(
            stringResource(Res.string.zmanim_passed, passed.size.toString()),
            stringResource(ZmanimRes.string.show),
            stringResource(ZmanimRes.string.hide),
        ) { passed.forEach { DayRow(today, it, onClick = opens(it)) } }
    }
    val next = ahead.filter { it.at != null }.minByOrNull { checkNotNull(openUntil(it)) }
    ahead.forEach { row ->
        val zman = factOf(row)
        val left = row.timeLeft(now)
        val mark =
            when {
                zman?.state == ZmanState.CAUTION -> awayText(zman)
                left == null || row != next -> null
                timeLeft -> row.at?.let { timeText(it, today.place.timeZone) }
                else -> leftText(left)
            }
        DayRow(
            today,
            row,
            strong = row == next,
            value = if (timeLeft) left?.let { durationText(it) } else null,
            mark = mark,
            open = zman?.openBy,
            onClick = opens(row),
        )
    }
}

/**
 * One [row] of [day], which says why where it has no time, and names the date of a time that is not on the day's own. One
 * that is over by his shita alone says by which it is still [open].
 */
@Composable
internal fun DayRow(
    day: ZmanimDay,
    row: ZmanRow,
    strong: Boolean = false,
    value: String? = null,
    mark: String? = null,
    open: OpenShita? = null,
    onClick: (() -> Unit)? = null,
) = ZmanLine(
    row,
    day.place.timeZone,
    strong,
    value,
    mark,
    note = open?.let { openText(it, day.place.timeZone) } ?: timeNote(row.at, day.date, day.place, day.sun),
    isOver = open != null,
    onClick,
)
