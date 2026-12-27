package app.fortyseah.ui.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.navigationevent.NavigationEventTransitionState.InProgress
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.parts.Hint
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.parts.press
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.engine.facts.MikvahNights
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.places.Place
import app.fortyseah.ui.EntryDraft
import app.fortyseah.ui.model.FillColors
import app.fortyseah.ui.model.fillColors
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.delete_note
import app.fortyseah.ui.res.delete_title
import app.fortyseah.ui.res.entry_delete
import app.fortyseah.ui.res.entry_save
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_needs_time
import app.fortyseah.ui.res.hint_paused
import app.fortyseah.ui.res.hint_submit
import app.fortyseah.ui.res.hint_which_night
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.submit_seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.time.TimeSource

/** While [running], reports the time passed to [onTick] about ten times a second, for an auto-save countdown. */
@Composable
private fun CountdownTicker(
    running: Boolean,
    onTick: (Duration) -> Unit,
) {
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = TimeSource.Monotonic.markNow()
        while (isActive) {
            delay(TICK_MS)
            val mark = TimeSource.Monotonic.markNow()
            onTick(mark - last)
            last = mark
        }
    }
}

/**
 * The entry screen's foot: the hint, Submit or Save, or a button for each night a mikvah can be of, and Delete when
 * editing. [ahead] when the entry is of tonight's mikvah and nightfall has not come.
 */
@Composable
internal fun CountdownArea(
    draft: EntryDraft,
    entryDay: (EntryType, Instant, Place) -> LocalDate,
    nights: MikvahNights?,
    ahead: Boolean,
    actions: EntryActions,
) {
    val p = LocalPalette.current
    val autoSave = draft.autoSave
    val enabled = draft.timeChosen
    CountdownTicker(autoSave.running && enabled, actions::tick)
    // A Back gesture held over the page pauses it, so it cannot save what letting go of Back cancels.
    val back = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    LaunchedEffect(back, actions) { back?.transitionState?.collect { if (it is InProgress) actions.pause() } }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        val hint =
            when {
                draft.nights.isNotEmpty() -> stringResource(Res.string.hint_which_night)
                !draft.timeChosen -> stringResource(Res.string.hint_needs_time)
                draft.editing != null -> ""
                autoSave.running -> stringResource(Res.string.hint_counting)
                ahead -> stringResource(Res.string.hint_submit)
                autoSave.total == null -> ""
                else -> stringResource(Res.string.hint_paused)
            }
        Hint(hint, align = TextAlign.Center)
        val colors = p.fillColors(draft.type)
        if (nights != null && draft.nights.isNotEmpty()) {
            draft.nights.forEach { night ->
                MainButton(
                    nightText(night, nights),
                    { actions.saveNight(night) },
                    fill = color(colors.fill),
                    onFill = color(colors.onFill),
                )
            }
        } else {
            SubmitButton(draft, colors, actions::submit)
        }
        draft.editing?.let { stored ->
            val delete = stringResource(Res.string.entry_delete)
            val ask =
                askFirst<StoredEntry>(
                    stringResource(Res.string.delete_title),
                    delete,
                    { entryLines(it, entryDay) + stringResource(Res.string.delete_note) },
                ) { actions.deleteEditing() }
            QuietButton(delete, { ask(stored) }, tint = color(p.textMuted))
        }
    }
}

/** Submit, or Save when editing, in its type's [colors]; it shows the seconds left while the countdown runs. */
@Composable
private fun SubmitButton(
    draft: EntryDraft,
    colors: FillColors,
    onSubmit: () -> Unit,
) {
    val autoSave = draft.autoSave
    val enabled = draft.timeChosen
    val seconds = autoSave.secondsShown
    val action = stringResource(if (draft.editing != null) Res.string.entry_save else Res.string.submit)
    Box(
        Modifier
            .fillMaxWidth()
            .height(Sizes.Button)
            .clip(CircleShape)
            .background(color(colors.fill).copy(alpha = if (enabled) 1f else 0.4f))
            .press(onSubmit, label = action, enabled = enabled),
        contentAlignment = Alignment.Center,
    ) {
        // The part of the countdown already passed, darker, filling in the reading direction.
        val rtl = layoutIsRtl()
        Box(
            Modifier
                .align(if (rtl) Alignment.CenterEnd else Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(autoSave.progress)
                .background(Color.Black.copy(alpha = 0.22f)),
        )
        Text(
            if (seconds != null && enabled) stringResource(Res.string.submit_seconds, "$seconds") else action,
            color = color(colors.onFill),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

private const val TICK_MS = 100L
