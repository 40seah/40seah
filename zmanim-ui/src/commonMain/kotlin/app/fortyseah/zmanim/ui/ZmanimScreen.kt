package app.fortyseah.zmanim.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import app.fortyseah.design.parts.GoToDate
import app.fortyseah.design.parts.HomePager
import app.fortyseah.design.parts.HomePagerState
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.IconToggle
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.PageTitle
import app.fortyseah.design.parts.PagerHeading
import app.fortyseah.design.parts.PullDown
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.pageSides
import app.fortyseah.design.parts.rememberHomePager
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.Sizes
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.model.ZmanRow
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.nextZman
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.date_year
import app.fortyseah.zmanim.ui.res.shabbos
import app.fortyseah.zmanim.ui.res.zmanim_all
import app.fortyseah.zmanim.ui.res.zmanim_options
import app.fortyseah.zmanim.ui.res.zmanim_other_city
import app.fortyseah.zmanim.ui.res.zmanim_settings_open
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.timeOrDash
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The Zmanim tab: a day's key times at [place], a page a day, opening on [shownDay] or today ([onDayShown] hears the
 * day on show). Its pull-down holds another city, all times, the date picker and the settings, hinted once.
 */
@Composable
fun ZmanimScreen(
    place: Place,
    shownDay: LocalDate?,
    revision: Any,
    day: (LocalDate) -> ZmanimDay,
    now: Instant,
    full: Boolean,
    otherCity: Boolean,
    onDayShown: (LocalDate) -> Unit,
    onToggleFull: () -> Unit,
    onOtherCity: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onStripHinted: (() -> Unit)? = null,
) {
    val today = place.dateOf(now)
    // Another city can be a day ahead: the pages follow its today, keeping the day on show.
    val pager = rememberDayPager(place.timeZone) { shownDay?.let(today::daysUntil) ?: 0 }
    DayPages(
        place,
        today,
        pager,
        revision to full,
        day,
        strip = {
            IconToggle(LineIcon.GLOBE, stringResource(Res.string.zmanim_other_city), otherCity) { onOtherCity() }
            IconToggle(LineIcon.CLOCK, stringResource(Res.string.zmanim_all), full) { onToggleFull() }
            GoToDay(pager, today)
            IconAction(LineIcon.SETTINGS, stringResource(Res.string.zmanim_settings_open), onSettings, filled = true)
        },
        modifier,
        onStripHinted,
        onDayShown,
    ) { zmanim ->
        // Times, the next one to come in full ink
        Section(null) {
            ZmanRows(zmanim.rows, place.timeZone, nextZman(zmanim.rows, now).takeIf { zmanim.date == today })
        }
    }
}

/**
 * The frame of a Zmanim tab: [place]'s name over [pager]'s pages of days ([onDayShown] hears the one on show), each a
 * date over the app's own [page] of that [day]. A pull-down holds the app's icons, the [strip], hinted once.
 */
@Composable
fun DayPages(
    place: Place,
    today: LocalDate,
    pager: HomePagerState,
    revision: Any,
    day: (LocalDate) -> ZmanimDay,
    strip: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onStripHinted: (() -> Unit)? = null,
    onDayShown: (LocalDate) -> Unit = {},
    page: @Composable (ZmanimDay) -> Unit,
) = PullDown(
    stringResource(Res.string.zmanim_options),
    strip = {
        Spacer(Modifier.weight(1f))
        strip()
    },
    modifier,
    onStripHinted,
) { handle, _ ->
    handle()
    val short = LocalWindowInfo.current.containerDpSize.height < Sizes.HeadingsWindow
    val most = if (short) SHORT_WINDOW_FONT_SCALE else Float.MAX_VALUE
    CapFontScale(most) { PageTitle(placeName(place), Modifier.pageSides()) }
    HomePager(pager, Modifier.weight(1f).fillMaxWidth(), { onDayShown(today.plusDays(it)) }) { offset ->
        val date = today.plusDays(offset)
        val zmanim = remember(date, revision, place) { day(date) }
        Column(Modifier.scrollingPage()) {
            CapFontScale(most) { DayHeading(zmanim, today, pager.toToday(offset)) }
            page(zmanim)
        }
    }
}

/** The heading of a page of [day]'s times: its date, with the year if it is not [today]'s, over its Hebrew date. */
@Composable
private fun DayHeading(
    day: ZmanimDay,
    today: LocalDate,
    toToday: (() -> Unit)?,
) {
    val date = shortDateText(day.date)
    PagerHeading(
        if (day.date.year == today.year) {
            date
        } else {
            stringResource(Res.string.date_year, date, day.date.year.toString())
        },
        dateLineText(listOfNotNull(hebrewDateText(day.hebrewDate), restDayName(day.calendarDay))),
        toToday,
    )
}

/** The pages of days counted from today, [start] days from it, made anew when [of] changes. */
@Composable
fun rememberDayPager(
    of: Any,
    start: () -> Int = { 0 },
): HomePagerState = key(of) { rememberHomePager(remember { start() }, DAYS_EACH_WAY) }

/** The date picker's icon, which moves [pager]'s pages of days to the date picked. */
@Composable
fun GoToDay(
    pager: HomePagerState,
    today: LocalDate,
) {
    val shown = { today.plusDays(pager.shown) }
    GoToDate(
        shown,
        { shown().let { it..it } },
        { today.plusDays(-DAYS_EACH_WAY)..today.plusDays(DAYS_EACH_WAY) },
    ) { pager.go(today.daysUntil(it)) }
}

/** How many days a page of times reaches each way: at least ten years, as far as the calendar does. */
private const val DAYS_EACH_WAY = 10 * 366

/** A list of times, each a [ZmanLine]; [next] stands out. */
@Composable
fun ZmanRows(
    rows: List<ZmanRow>,
    tz: TimeZone,
    next: ZmanRow? = null,
) = rows.forEach { ZmanLine(it, tz, strong = it == next) }

/**
 * One time, named, over how it is found or a [note]; [strong] in full ink, struck through if it [isOver]. A [value] stands
 * in for it, [valueAtEnd] keeps it by a long name, a [mark] picks the row out, and [onClick] opens the zman's sheet.
 */
@Composable
fun ZmanLine(
    row: ZmanRow,
    tz: TimeZone,
    strong: Boolean,
    value: String? = null,
    mark: String? = null,
    note: String? = null,
    isOver: Boolean = false,
    valueAtEnd: Boolean = false,
    onClick: (() -> Unit)? = null,
) = ListRow(
    zmanName(row.title),
    detail = note ?: row.how?.let { howText(it) },
    value = value ?: timeOrDash(row.at, tz),
    onClick = onClick,
    opens = false,
    strong = strong,
    mark = mark,
    isOver = isOver,
    valueAtEnd = valueAtEnd,
)

/** "Shabbos", "Pesach" or null on a weekday. */
@Composable
private fun restDayName(day: CalendarDay): String? =
    when {
        day.isYomTov -> holidayText(day)
        day.isShabbos -> stringResource(Res.string.shabbos)
        else -> null
    }

/** The most the headings grow in a short window, such as a small phone's on its side: past it no time shows at first. */
private const val SHORT_WINDOW_FONT_SCALE = 1.2f
