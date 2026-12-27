package app.fortyseah.zmanim.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.GoToDate
import app.fortyseah.design.parts.HomePager
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.IconToggle
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.PageTitle
import app.fortyseah.design.parts.PagerHeading
import app.fortyseah.design.parts.PullDown
import app.fortyseah.design.parts.PullDownHandle
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.pageSides
import app.fortyseah.design.parts.rememberHomePager
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.YomTov
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.model.ZmanRow
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.nextZman
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.date_year
import app.fortyseah.zmanim.ui.res.shabbos
import app.fortyseah.zmanim.ui.res.yomtov_pesach
import app.fortyseah.zmanim.ui.res.yomtov_rosh_hashana
import app.fortyseah.zmanim.ui.res.yomtov_shavuos
import app.fortyseah.zmanim.ui.res.yomtov_shemini_atzeres
import app.fortyseah.zmanim.ui.res.yomtov_simchas_torah
import app.fortyseah.zmanim.ui.res.yomtov_succos
import app.fortyseah.zmanim.ui.res.yomtov_yom_kippur
import app.fortyseah.zmanim.ui.res.zman_none
import app.fortyseah.zmanim.ui.res.zmanim_all
import app.fortyseah.zmanim.ui.res.zmanim_options
import app.fortyseah.zmanim.ui.res.zmanim_other_city
import app.fortyseah.zmanim.ui.res.zmanim_settings_open
import app.fortyseah.zmanim.ui.text.howText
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
    val pager =
        key(place.timeZone) { rememberHomePager(remember { shownDay?.let(today::daysUntil) ?: 0 }, DAYS_EACH_WAY) }
    PullDown(
        strip = {
            Spacer(Modifier.weight(1f))
            IconToggle(LineIcon.GLOBE, stringResource(Res.string.zmanim_other_city), otherCity) { onOtherCity() }
            IconToggle(LineIcon.CLOCK, stringResource(Res.string.zmanim_all), full) { onToggleFull() }
            val shown = { today.plusDays(pager.shown) }
            GoToDate(
                shown,
                { shown().let { it..it } },
                { today.plusDays(-DAYS_EACH_WAY)..today.plusDays(DAYS_EACH_WAY) },
            ) { pager.go(today.daysUntil(it)) }
            IconAction(LineIcon.SETTINGS, stringResource(Res.string.zmanim_settings_open), onSettings, filled = true)
        },
        modifier,
        onStripHinted,
    ) { toggle ->
        PullDownHandle(toggle, stringResource(Res.string.zmanim_options))
        PageTitle(placeName(place), Modifier.pageSides())
        HomePager(pager, Modifier.weight(1f).fillMaxWidth(), { onDayShown(today.plusDays(it)) }) { offset ->
            val date = today.plusDays(offset)
            val zmanim = remember(date, revision, place, full) { day(date) }
            Column(Modifier.scrollingPage()) {
                val hebrewDate = hebrewDateText(zmanim.hebrewDate)
                val title = shortDateText(date)
                PagerHeading(
                    if (date.year ==
                        today.year
                    ) {
                        title
                    } else {
                        stringResource(Res.string.date_year, title, date.year.toString())
                    },
                    restDayName(zmanim.calendarDay)?.let { dateLineText(hebrewDate, it) }
                        ?: hebrewDate,
                    pager.toToday(offset),
                )
                // Times, the next one to come in full ink
                Section(null) {
                    ZmanRows(zmanim.rows, place.timeZone, nextZman(zmanim.rows, now).takeIf { offset == 0 })
                }
            }
        }
    }
}

/**
 * A list of times, each named, with how it is found under it; [next] stands out. A dash where the sun does not reach
 * that position.
 */
@Composable
fun ZmanRows(
    rows: List<ZmanRow>,
    tz: TimeZone,
    next: ZmanRow? = null,
) = rows.forEach { row ->
    ListRow(
        stringResource(row.title),
        detail = row.how?.let { howText(it) },
        value = row.at?.let { timeText(it, tz) } ?: stringResource(Res.string.zman_none),
        strong = row == next,
    )
}

/** "Shabbat", "Pesach" or null on a weekday. */
@Composable
private fun restDayName(day: CalendarDay): String? {
    val yomTov = day.yomTov
    return when {
        yomTov != null -> {
            stringResource(
                when (yomTov) {
                    YomTov.ROSH_HASHANA -> Res.string.yomtov_rosh_hashana
                    YomTov.YOM_KIPPUR -> Res.string.yomtov_yom_kippur
                    YomTov.SUCCOS -> Res.string.yomtov_succos
                    YomTov.SHEMINI_ATZERES -> Res.string.yomtov_shemini_atzeres
                    YomTov.SIMCHAS_TORAH -> Res.string.yomtov_simchas_torah
                    YomTov.PESACH -> Res.string.yomtov_pesach
                    YomTov.SHAVUOS -> Res.string.yomtov_shavuos
                },
            )
        }

        day.isShabbos -> {
            stringResource(Res.string.shabbos)
        }

        else -> {
            null
        }
    }
}

/** At least ten years each way, as far as the calendar reaches. */
private const val DAYS_EACH_WAY = 10 * 366
