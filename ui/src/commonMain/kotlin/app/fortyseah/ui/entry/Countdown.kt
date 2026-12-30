package app.fortyseah.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.navigationevent.NavigationEventTransitionState.InProgress
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.parts.Hint
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.parts.inView
import app.fortyseah.design.res.delete
import app.fortyseah.design.res.save
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.engine.facts.MikvahNights
import app.fortyseah.engine.facts.WhenWasIt
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.places.Place
import app.fortyseah.ui.EntryDraft
import app.fortyseah.ui.model.FillColors
import app.fortyseah.ui.model.fillColors
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.delete_note
import app.fortyseah.ui.res.delete_title
import app.fortyseah.ui.res.entry_earlier
import app.fortyseah.ui.res.entry_now
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_needs_time
import app.fortyseah.ui.res.hint_paused
import app.fortyseah.ui.res.hint_submit
import app.fortyseah.ui.res.hint_when_was_it
import app.fortyseah.ui.res.hint_which_night
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.submit_seconds
import app.fortyseah.ui.text.askedDayLines
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.time.TimeSource
import app.fortyseah.design.res.Res as DesignRes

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
 * One answer to a question of the entry screen: its [label], with a [detail] under it such as a date. A screen reader
 * says that a tap does [action], where the label does not.
 */
internal data class AnswerButton(
    val label: String,
    val detail: String?,
    val action: String?,
    val onClick: () -> Unit,
)

/** A button for each answer, side by side where they fit. */
@Composable
private fun AnswerButtons(
    buttons: List<AnswerButton>,
    colors: FillColors,
) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(Space.Medium),
    verticalArrangement = Arrangement.spacedBy(Space.Medium),
) {
    buttons.forEach {
        // By the text size too, or a long day's name would break inside its word.
        Box(Modifier.weight(1f).widthIn(min = Sizes.HalfButton * LocalDensity.current.fontScale)) {
            MainButton(
                it.label,
                it.onClick,
                fill = color(colors.fill),
                onFill = color(colors.onFill),
                detail = it.detail,
                action = it.action,
            )
        }
    }
}

/**
 * The answers to when [draft], now of [day], was; none while nothing is asked, or only its time. Now has its date too
 * once [day] is not today's, [madeNow]. [onEarlier] opens the day and time to choose; any other answer saves the entry.
 */
@Composable
internal fun answersTo(
    draft: EntryDraft,
    day: LocalDate,
    nights: MikvahNights?,
    madeNow: LocalDate,
    actions: EntryActions,
    onEarlier: () -> Unit,
): List<AnswerButton> {
    val submit = stringResource(Res.string.submit)
    return when (val asked = draft.asked) {
        is WhenWasIt.Days -> {
            asked.dates.map {
                val (name, date) = askedDayLines(it, nights, madeNow)
                AnswerButton(name, date, submit) { actions.saveOn(it) }
            }
        }

        WhenWasIt.NowOrEarlier -> {
            val tz = draft.place.timeZone
            val pressed = if (day == madeNow) timeText(draft.at, tz) else dateTimeText(draft.at, tz)
            listOf(
                AnswerButton(stringResource(Res.string.entry_now), pressed, submit, actions::saveNow),
                AnswerButton(stringResource(Res.string.entry_earlier), null, null, onEarlier),
            )
        }

        WhenWasIt.Known, is WhenWasIt.TimeOf -> {
            emptyList()
        }
    }
}

/**
 * The entry screen's foot: the hint, Submit or Save with the seconds left while the countdown runs, or a button for
 * each of the [answers] to when it was, and Delete when editing.
 */
@Composable
internal fun CountdownArea(
    draft: EntryDraft,
    entryDay: (EntryType, Instant, Place) -> LocalDate,
    mikvahNights: (Place, StoredEntry?) -> MikvahNights,
    answers: List<AnswerButton>,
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
        Modifier.inView(answers.any()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        val hint =
            when {
                // A night can be still ahead.
                answers.any() && draft.type == EntryType.MIKVAH -> stringResource(Res.string.hint_which_night)

                answers.any() -> stringResource(Res.string.hint_when_was_it)

                !draft.timeChosen -> stringResource(Res.string.hint_needs_time)

                draft.editing != null || autoSave.total == null -> null

                autoSave.running -> stringResource(Res.string.hint_counting)

                autoSave.neverRan -> stringResource(Res.string.hint_submit)

                else -> stringResource(Res.string.hint_paused)
            }
        if (hint != null) Hint(hint, align = TextAlign.Center)
        val colors = p.fillColors(draft.type)
        val save = stringResource(if (draft.editing != null) DesignRes.string.save else Res.string.submit)
        if (answers.any()) {
            AnswerButtons(answers, colors)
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
            val delete = stringResource(DesignRes.string.delete)
            val ask =
                askFirst<StoredEntry>(
                    { stringResource(Res.string.delete_title) },
                    delete,
                    { entryLines(it, entryDay, mikvahNights) + stringResource(Res.string.delete_note) },
                ) { actions.deleteEditing() }
            QuietButton(delete, { ask(stored) }, tint = color(p.textMuted))
        }
    }
}

private const val TICK_MS = 100L
