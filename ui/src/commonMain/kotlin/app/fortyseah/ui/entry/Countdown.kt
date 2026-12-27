package app.fortyseah.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.navigationevent.NavigationEventTransitionState.InProgress
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.parts.Hint
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.engine.facts.MikvahNights
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.places.Place
import app.fortyseah.ui.EntryDraft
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
import app.fortyseah.ui.text.nightName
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
 * The entry screen's foot: the hint, Submit or Save with the seconds left while the countdown runs, or a button for
 * each night a mikvah can be of ([nights]), and Delete when editing.
 */
@Composable
internal fun CountdownArea(
    draft: EntryDraft,
    entryDay: (EntryType, Instant, Place) -> LocalDate,
    mikvahNights: (Place, StoredEntry?) -> MikvahNights,
    nights: MikvahNights?,
    actions: EntryActions,
) {
    val p = LocalPalette.current
    val autoSave = draft.autoSave
    val enabled = draft.timeChosen
    CountdownTicker(autoSave.running && enabled, actions::tick)
    // A Back gesture held over the page pauses it, so it cannot save what letting go of Back cancels.
    val back = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    LaunchedEffect(back, actions) { back?.transitionState?.collect { if (it is InProgress) actions.pause() } }
    val question = remember { BringIntoViewRequester() }
    val asks = draft.nights.isNotEmpty()
    LaunchedEffect(asks) {
        if (!asks) return@LaunchedEffect
        // In a short room it is below the body, and it is placed by the second frame.
        repeat(2) { withFrameNanos {} }
        question.bringIntoView()
    }
    Column(
        Modifier.bringIntoViewRequester(question),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        val hint =
            when {
                asks -> stringResource(Res.string.hint_which_night)
                !draft.timeChosen -> stringResource(Res.string.hint_needs_time)
                draft.editing != null || autoSave.total == null -> null
                autoSave.running -> stringResource(Res.string.hint_counting)
                autoSave.neverRan -> stringResource(Res.string.hint_submit)
                else -> stringResource(Res.string.hint_paused)
            }
        if (hint != null) Hint(hint, align = TextAlign.Center)
        val colors = p.fillColors(draft.type)
        val save = stringResource(if (draft.editing != null) Res.string.entry_save else Res.string.submit)
        if (nights != null && asks) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.Medium),
                verticalArrangement = Arrangement.spacedBy(Space.Medium),
            ) {
                draft.nights.forEach { night ->
                    val date = shortDateText(night)
                    val name = nightName(night, nights)
                    Box(Modifier.weight(1f).widthIn(min = Sizes.HalfButton)) {
                        MainButton(
                            name ?: date,
                            { actions.saveNight(night) },
                            fill = color(colors.fill),
                            onFill = color(colors.onFill),
                            detail = date.takeIf { name != null },
                            action = save,
                        )
                    }
                }
            }
        } else {
            val seconds = autoSave.secondsShown.takeIf { enabled }
            MainButton(
                if (seconds != null) stringResource(Res.string.submit_seconds, "$seconds") else save,
                actions::submit,
                enabled,
                fill = color(colors.fill),
                onFill = color(colors.onFill),
                passed = autoSave.progress,
                action = save,
            )
        }
        draft.editing?.let { stored ->
            val delete = stringResource(Res.string.entry_delete)
            val ask =
                askFirst<StoredEntry>(
                    stringResource(Res.string.delete_title),
                    delete,
                    { entryLines(it, entryDay, mikvahNights) + stringResource(Res.string.delete_note) },
                ) { actions.deleteEditing() }
            QuietButton(delete, { ask(stored) }, tint = color(p.textMuted))
        }
    }
}

private const val TICK_MS = 100L
