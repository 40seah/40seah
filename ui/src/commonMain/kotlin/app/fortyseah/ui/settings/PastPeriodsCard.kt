package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.fortyseah.engine.time.Onah
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.PastPeriods
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.past_add
import app.fortyseah.ui.res.past_already
import app.fortyseah.ui.res.past_day
import app.fortyseah.ui.res.past_intro
import app.fortyseah.ui.res.past_mikvah_question
import app.fortyseah.ui.res.past_needs_place
import app.fortyseah.ui.res.past_night
import app.fortyseah.ui.res.past_not_yet
import app.fortyseah.ui.res.past_remove
import app.fortyseah.ui.res.past_save
import app.fortyseah.ui.res.past_went
import app.fortyseah.ui.res.settings_past_periods
import app.fortyseah.ui.res.setup_skip
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The Past periods card: the last few start dates, each by day or at night, newest first, up to six, and whether
 * she went to the mikvah since the latest. Saving adds them as sightings; ones saved before show above.
 */
@Composable
fun PastPeriodsCard(
    model: AppModel,
    onBack: (() -> Unit)?,
    onDone: () -> Unit,
    onSkip: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    var periods by remember { mutableStateOf(emptyList<PastPeriod>()) }
    var went by remember { mutableStateOf<Boolean?>(null) }
    var picking by remember { mutableStateOf(false) }
    val hasPlace = remember(model.revision, model.currentPlace) { model.place() != null }
    val today = remember(model.revision) { model.place()?.let { model.now().toLocalDateTime(it.timeZone).date } }
    val saved = remember(model.revision) { model.sightingDates().take(PastPeriods.MAX) }
    // Only the newest period needs the question; one already saved and newer has its own entries.
    val asks = periods.isNotEmpty() && saved.none { it > periods.first().date }

    CardPage(
        stringResource(Res.string.settings_past_periods),
        onBack,
        bottom = {
            Column {
                MainButton(
                    stringResource(Res.string.past_save),
                    enabled = hasPlace && periods.isNotEmpty() && (went != null || !asks),
                    onClick = { if (model.savePastPeriods(periods, went == true)) onDone() },
                )
                if (onSkip != null) {
                    QuietButton(stringResource(Res.string.setup_skip), onSkip, Modifier.fillMaxWidth())
                }
            }
        },
    ) {
        Note(stringResource(Res.string.past_intro))
        if (!hasPlace) Note(stringResource(Res.string.past_needs_place))
        if (saved.isNotEmpty()) {
            // Saved periods are entries now: they change or go from the calendar, so here they only show.
            Section(stringResource(Res.string.past_already)) { saved.forEach { ListRow(shortDateText(it)) } }
        }
        if (periods.isNotEmpty()) {
            Section(null) {
                periods.forEach { period ->
                    // The date and Remove on one line, Day and Night under them: the Night label is long in every
                    // language, so all four never fit on one line of a phone.
                    Column(
                        Modifier.fillMaxWidth().padding(start = Space.Large, end = Space.Small, bottom = Space.Small),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = Sizes.Touch),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                shortDateText(period.date),
                                style = MaterialTheme.typography.bodyLarge,
                                color = color(p.text),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { periods = periods - period }) {
                                Text(stringResource(Res.string.past_remove), color = color(p.textMuted))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.Small)) {
                            val onahs = listOf(Onah.DAY to Res.string.past_day, Onah.NIGHT to Res.string.past_night)
                            onahs.forEach { (onah, name) ->
                                FilterChip(
                                    selected = period.onah == onah,
                                    onClick = {
                                        periods = periods.map { if (it == period) it.copy(onah = onah) else it }
                                    },
                                    label = { Text(stringResource(name)) },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (periods.size < PastPeriods.MAX && today != null) {
            OutlinedButton(
                onClick = { picking = true },
                modifier = Modifier.fillMaxWidth().padding(vertical = Space.Medium),
            ) {
                Text(stringResource(Res.string.past_add), color = color(p.text))
            }
        }
        if (asks) {
            // Only the latest needs asking: each earlier one is followed by another period, so it was closed.
            Section(stringResource(Res.string.past_mikvah_question, shortDateText(periods.first().date))) {
                ChoiceRow(stringResource(Res.string.past_went), selected = went == true, onClick = { went = true })
                ChoiceRow(stringResource(Res.string.past_not_yet), selected = went == false, onClick = { went = false })
            }
        }
    }

    if (picking && today != null) {
        DateDialog(
            initial = null,
            latest = today,
            confirm = stringResource(Res.string.past_add),
            onDone = {
                if (it != null && it !in saved) periods = PastPeriods.add(periods, PastPeriod(it, Onah.DAY))
                picking = false
            },
        )
    }
}
