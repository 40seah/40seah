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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.time.Onah
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.PastPeriods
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
            SectionLabel(stringResource(Res.string.past_already))
            saved.forEach {
                Text(
                    shortDateText(it),
                    style = MaterialTheme.typography.bodyLarge,
                    color = color(p.textMuted),
                )
            }
            HorizontalDivider(color = color(p.border))
        }
        periods.forEach { period ->
            // The date and Remove on one line, Day and Night under them: the Night label is long in every
            // language, so all four never fit on one line of a phone.
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OnahChip(stringResource(Res.string.past_day), period.onah == Onah.DAY) {
                        periods = periods.map { if (it == period) it.copy(onah = Onah.DAY) else it }
                    }
                    OnahChip(stringResource(Res.string.past_night), period.onah == Onah.NIGHT) {
                        periods = periods.map { if (it == period) it.copy(onah = Onah.NIGHT) else it }
                    }
                }
            }
            HorizontalDivider(color = color(p.border))
        }
        if (periods.size < PastPeriods.MAX && today != null) {
            OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Text(stringResource(Res.string.past_add), color = color(p.text))
            }
        }
        if (asks) {
            // Only the latest needs asking: each earlier one is followed by another period, so it was closed.
            SectionLabel(stringResource(Res.string.past_mikvah_question, shortDateText(periods.first().date)))
            ChoiceRow(stringResource(Res.string.past_went), selected = went == true, onClick = { went = true })
            ChoiceRow(stringResource(Res.string.past_not_yet), selected = went == false, onClick = { went = false })
        }
    }

    if (picking && today != null) {
        PastDateDialog(
            today = today,
            onPick = {
                if (it !in saved) periods = PastPeriods.add(periods, PastPeriod(it, Onah.DAY))
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun OnahChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

/** A date picker that offers only today and earlier days. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PastDateDialog(
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val last = today.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    val state =
        rememberDatePickerState(
            selectableDates =
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= last

                    override fun isSelectableYear(year: Int): Boolean = year <= today.year
                },
        )
    val ok = stringResource(Res.string.past_add)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onPick(Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date)
                }
            }) { Text(ok) }
        },
    ) { DatePicker(state) }
}
