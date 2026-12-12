package app.fortyseah.ui.zmanim

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.YomTov
import app.fortyseah.ui.ZmanimDay
import app.fortyseah.ui.model.TwilightValue
import app.fortyseah.ui.model.Zman
import app.fortyseah.ui.model.nextZman
import app.fortyseah.ui.place.placeName
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.day_next
import app.fortyseah.ui.res.day_previous
import app.fortyseah.ui.res.day_title
import app.fortyseah.ui.res.shabbos
import app.fortyseah.ui.res.yomtov_pesach
import app.fortyseah.ui.res.yomtov_rosh_hashana
import app.fortyseah.ui.res.yomtov_shavuos
import app.fortyseah.ui.res.yomtov_shemini_atzeres
import app.fortyseah.ui.res.yomtov_simchas_torah
import app.fortyseah.ui.res.yomtov_succos
import app.fortyseah.ui.res.yomtov_yom_kippur
import app.fortyseah.ui.res.zman_candle_lighting
import app.fortyseah.ui.res.zman_dawn
import app.fortyseah.ui.res.zman_havdalah
import app.fortyseah.ui.res.zman_midday
import app.fortyseah.ui.res.zman_nightfall
import app.fortyseah.ui.res.zman_none
import app.fortyseah.ui.res.zman_sunrise
import app.fortyseah.ui.res.zman_sunset
import app.fortyseah.ui.res.zmanim_all
import app.fortyseah.ui.res.zmanim_back_here
import app.fortyseah.ui.res.zmanim_fewer
import app.fortyseah.ui.res.zmanim_other_city
import app.fortyseah.ui.res.zmanim_rule_degrees
import app.fortyseah.ui.res.zmanim_rule_minutes
import app.fortyseah.ui.res.zmanim_today
import app.fortyseah.ui.text.hebrewDateText
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.StringResource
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
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        // Place
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                placeName(day.place),
                style = MaterialTheme.typography.titleLarge,
                color = color(p.text),
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            TextButton(onClick = if (otherCity) onBackHere else onOtherCity) {
                Text(
                    stringResource(if (otherCity) Res.string.zmanim_back_here else Res.string.zmanim_other_city),
                    color = color(p.text),
                )
            }
        }

        // Day, with arrows to the next and previous days
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Arrow("‹", stringResource(Res.string.day_previous)) { onMove(-1) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(Res.string.day_title, shortDateText(day.date), hebrewDateText(day.hebrewDate)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = color(p.text),
                )
                restDayName(day.calendarDay)?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = color(p.textMuted))
                }
                if (!isToday) {
                    TextButton(
                        onClick = onToday,
                    ) { Text(stringResource(Res.string.zmanim_today), color = color(p.text)) }
                }
            }
            Arrow("›", stringResource(Res.string.day_next)) { onMove(1) }
        }

        // Times
        day.rows.forEach { row ->
            val highlighted = row.zman == next
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .then(
                        if (highlighted) {
                            Modifier.background(color(p.surfaceMuted), RoundedCornerShape(10.dp))
                        } else {
                            Modifier
                        },
                    ).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(zmanName(row.zman)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = color(p.text),
                )
                Text(
                    row.at?.let { timeText(it, tz) } ?: stringResource(Res.string.zman_none),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
                    color = color(p.text),
                )
            }
            HorizontalDivider(color = color(p.border))
        }
        TextButton(onClick = onToggleFull, modifier = Modifier.padding(top = 4.dp)) {
            Text(stringResource(if (full) Res.string.zmanim_fewer else Res.string.zmanim_all), color = color(p.text))
        }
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
            modifier = Modifier.padding(vertical = 12.dp),
        )
    }
}

@Composable
private fun Arrow(
    sign: String,
    description: String,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = description }) {
        Text(sign, style = MaterialTheme.typography.headlineSmall, color = color(LocalPalette.current.text))
    }
}

private fun zmanName(zman: Zman): StringResource =
    when (zman) {
        Zman.DAWN -> Res.string.zman_dawn
        Zman.SUNRISE -> Res.string.zman_sunrise
        Zman.MIDDAY -> Res.string.zman_midday
        Zman.CANDLE_LIGHTING -> Res.string.zman_candle_lighting
        Zman.SUNSET -> Res.string.zman_sunset
        Zman.NIGHTFALL -> Res.string.zman_nightfall
        Zman.HAVDALAH -> Res.string.zman_havdalah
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
