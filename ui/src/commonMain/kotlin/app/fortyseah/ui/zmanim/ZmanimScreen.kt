package app.fortyseah.ui.zmanim

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.YomTov
import app.fortyseah.ui.ZmanimDay
import app.fortyseah.ui.model.TwilightValue
import app.fortyseah.ui.model.Zman
import app.fortyseah.ui.model.ZmanRow
import app.fortyseah.ui.model.nextZman
import app.fortyseah.ui.parts.ArrowButton
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.PageTitle
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.place.placeName
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.day_next
import app.fortyseah.ui.res.day_previous
import app.fortyseah.ui.res.shabbos
import app.fortyseah.ui.res.yomtov_pesach
import app.fortyseah.ui.res.yomtov_rosh_hashana
import app.fortyseah.ui.res.yomtov_shavuos
import app.fortyseah.ui.res.yomtov_shemini_atzeres
import app.fortyseah.ui.res.yomtov_simchas_torah
import app.fortyseah.ui.res.yomtov_succos
import app.fortyseah.ui.res.yomtov_yom_kippur
import app.fortyseah.ui.res.zman_none
import app.fortyseah.ui.res.zmanim_all
import app.fortyseah.ui.res.zmanim_back_here
import app.fortyseah.ui.res.zmanim_fewer
import app.fortyseah.ui.res.zmanim_other_city
import app.fortyseah.ui.res.zmanim_rule_degrees
import app.fortyseah.ui.res.zmanim_rule_minutes
import app.fortyseah.ui.res.zmanim_today
import app.fortyseah.ui.text.dayTitleText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The Zmanim tab: a short list of key times for one day at one place, the full list one tap away, other days by
 * the arrows and another city by search. The times follow the selected custom's rules.
 */
@Composable
fun ZmanimScreen(
    day: ZmanimDay,
    now: Instant,
    isToday: Boolean,
    full: Boolean,
    otherCity: Boolean,
    onMove: (Int) -> Unit,
    onToday: () -> Unit,
    onToggleFull: () -> Unit,
    onOtherCity: () -> Unit,
    onBackHere: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val tz = day.place.timeZone
    val next = if (isToday) nextZman(day.rows, now) else null
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = Space.Large, end = Space.Large, bottom = Space.End),
    ) {
        // Place
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PageTitle(placeName(day.place), Modifier.weight(1f))
            QuietButton(
                stringResource(if (otherCity) Res.string.zmanim_back_here else Res.string.zmanim_other_city),
                if (otherCity) onBackHere else onOtherCity,
            )
        }

        // Day, with arrows to the next and previous days
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ArrowButton("‹", stringResource(Res.string.day_previous)) { onMove(-1) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    dayTitleText(day.date, day.hebrewDate),
                    style = MaterialTheme.typography.bodyLarge,
                    color = color(p.text),
                )
                restDayName(day.calendarDay)?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = color(p.textMuted))
                }
                if (!isToday) {
                    QuietButton(stringResource(Res.string.zmanim_today), onToday)
                }
            }
            ArrowButton("›", stringResource(Res.string.day_next)) { onMove(1) }
        }

        // Times, the next one to come in full ink
        Section(null) { ZmanRows(day.rows, tz, next) }
        QuietButton(
            stringResource(if (full) Res.string.zmanim_fewer else Res.string.zmanim_all),
            onToggleFull,
            Modifier.padding(top = Space.Tight),
        )
        Text(
            when (val rule = day.nightfall) {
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
