package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.engine.time.Onah
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.PastPeriods
import app.fortyseah.ui.parts.CardPage
import app.fortyseah.ui.parts.Chip
import app.fortyseah.ui.parts.ChipsBlock
import app.fortyseah.ui.parts.Choices
import app.fortyseah.ui.parts.DateDialog
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.MainButtonOrSkip
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.OutlineButton
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.rememberPlace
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
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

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
    val place = model.rememberPlace()
    val hasPlace = place != null
    val today = remember(place) { place?.let { model.now().toLocalDateTime(it.timeZone).date } }
    val saved = remember(model.revision) { model.sightingDates().take(PastPeriods.MAX) }
    // Only the newest period needs the question; one already saved and newer has its own entries.
    val asks = periods.isNotEmpty() && saved.none { it > periods.first().date }

    CardPage(
        stringResource(Res.string.settings_past_periods),
        onBack,
        bottom = {
            MainButtonOrSkip(
                stringResource(Res.string.past_save),
                onClick = { if (model.savePastPeriods(periods, went == true)) onDone() },
                onSkip = onSkip,
                enabled = hasPlace && periods.isNotEmpty() && (went != null || !asks),
            )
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
                    // The date and Remove (under the date when they do not fit side by side), Day and Night under
                    // them: the Night label is long in every language, so all four never fit on one line of a phone.
                    Column {
                        RowFrame(shortDateText(period.date), trailing = {
                            QuietButton(
                                stringResource(Res.string.past_remove),
                                { periods = periods - period },
                                tint = color(p.textMuted),
                            )
                        })
                        ChipsBlock(null) {
                            val onahs = listOf(Onah.DAY to Res.string.past_day, Onah.NIGHT to Res.string.past_night)
                            onahs.forEach { (onah, name) ->
                                Chip(stringResource(name), selected = period.onah == onah, onClick = {
                                    periods = periods.map { if (it == period) it.copy(onah = onah) else it }
                                })
                            }
                        }
                    }
                }
            }
        }
        if (periods.size < PastPeriods.MAX && today != null) {
            OutlineButton(
                stringResource(Res.string.past_add),
                { picking = true },
                Modifier.fillMaxWidth().padding(vertical = Space.Medium),
            )
        }
        if (asks) {
            // Only the latest needs asking: each earlier one is followed by another period, so it was closed.
            Choices(
                listOf(true, false),
                selected = went,
                label = { stringResource(if (it == true) Res.string.past_went else Res.string.past_not_yet) },
                title = stringResource(Res.string.past_mikvah_question, shortDateText(periods.first().date)),
            ) { went = it }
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
