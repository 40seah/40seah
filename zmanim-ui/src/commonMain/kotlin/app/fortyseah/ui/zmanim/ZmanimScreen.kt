package app.fortyseah.ui.zmanim

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.fortyseah.design.res.date_line
import app.fortyseah.design.res.date_year
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.YomTov
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.model.TwilightValue
import app.fortyseah.ui.model.Zman
import app.fortyseah.ui.model.ZmanRow
import app.fortyseah.ui.model.ZmanimDay
import app.fortyseah.ui.model.nextZman
import app.fortyseah.ui.parts.Chip
import app.fortyseah.ui.parts.GoToDate
import app.fortyseah.ui.parts.HomePager
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.PageTitle
import app.fortyseah.ui.parts.PagerHeading
import app.fortyseah.ui.parts.PullDown
import app.fortyseah.ui.parts.PullDownHandle
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.pageSides
import app.fortyseah.ui.parts.rememberHomePager
import app.fortyseah.ui.parts.scrollingPage
import app.fortyseah.ui.place.placeName
import app.fortyseah.ui.text.hebrewDateText
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import app.fortyseah.zmanim.ui.res.Res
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
import app.fortyseah.zmanim.ui.res.zmanim_back_here
import app.fortyseah.zmanim.ui.res.zmanim_fewer
import app.fortyseah.zmanim.ui.res.zmanim_options
import app.fortyseah.zmanim.ui.res.zmanim_other_city
import app.fortyseah.zmanim.ui.res.zmanim_rule_degrees
import app.fortyseah.zmanim.ui.res.zmanim_rule_minutes
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/**
 * The Zmanim tab: a day's key times at [place], a page a day, opening on [shownDay] or today ([onDayShown] hears the
 * day on show). Its pull-down holds another city, all times and the date picker, hinted once like the calendar's.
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
    onBackHere: () -> Unit,
    modifier: Modifier = Modifier,
    onStripHinted: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val today = now.toLocalDateTime(place.timeZone).date
    // Another city can be a day ahead: the pages follow its today, keeping the day on show.
    val pager =
        key(place.timeZone) { rememberHomePager(remember { shownDay?.let(today::daysUntil) ?: 0 }, DAYS_EACH_WAY) }
    PullDown(
        strip = {
            // With large text the chips scroll sideways, so the picker keeps its place at the end.
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Space.Medium),
            ) {
                Chip(
                    stringResource(if (otherCity) Res.string.zmanim_back_here else Res.string.zmanim_other_city),
                    if (otherCity) onBackHere else onOtherCity,
                )
                Chip(stringResource(if (full) Res.string.zmanim_fewer else Res.string.zmanim_all), onToggleFull)
            }
            val shown = { today.plusDays(pager.shown) }
            GoToDate(
                shown,
                { shown().let { it..it } },
                { today.plusDays(-DAYS_EACH_WAY)..today.plusDays(DAYS_EACH_WAY) },
            ) { pager.go(today.daysUntil(it)) }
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
                        stringResource(DesignRes.string.date_year, title, date.year.toString())
                    },
                    restDayName(zmanim.calendarDay)?.let { stringResource(DesignRes.string.date_line, hebrewDate, it) }
                        ?: hebrewDate,
                    pager.toToday(offset),
                )
                // Times, the next one to come in full ink
                Section(null) {
                    ZmanRows(zmanim.rows, place.timeZone, nextZman(zmanim.rows, now).takeIf { offset == 0 })
                }
                Text(
                    when (val rule = zmanim.nightfall) {
                        is TwilightRule.MinutesAfterSunset -> {
                            stringResource(Res.string.zmanim_rule_minutes, rule.minutes.toString())
                        }

                        is TwilightRule.DegreesBelowHorizon -> {
                            stringResource(Res.string.zmanim_rule_degrees, TwilightValue.tenths(rule.degrees))
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = color(p.textMuted),
                    modifier = Modifier.padding(horizontal = Space.Tight, vertical = Space.Medium),
                )
            }
        }
    }
}

/** A list of times, each named; [next] stands out. Missing where the sun does not reach that position. */
@Composable
fun ZmanRows(
    rows: List<ZmanRow>,
    tz: TimeZone,
    next: Zman? = null,
) = rows.forEach { row ->
    ListRow(
        stringResource(row.zman.title),
        value = row.at?.let { timeText(it, tz) } ?: stringResource(Res.string.zman_none),
        strong = row.zman == next,
    )
}

/** "Shabbos", "Pesach" or null on a weekday. */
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
