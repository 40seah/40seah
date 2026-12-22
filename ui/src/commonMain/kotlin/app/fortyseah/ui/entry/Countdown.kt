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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.navigationevent.NavigationEventTransitionState.InProgress
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.EntryDraft
import app.fortyseah.ui.Page
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.fillColors
import app.fortyseah.ui.parts.Hint
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.askFirst
import app.fortyseah.ui.parts.press
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.delete_note
import app.fortyseah.ui.res.delete_title
import app.fortyseah.ui.res.entry_delete
import app.fortyseah.ui.res.entry_save
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_needs_time
import app.fortyseah.ui.res.hint_paused
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.submit_seconds
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.theme.layoutIsRtl
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.time.TimeSource

/** What a screen with an auto-save countdown does with it. */
interface CountdownActions {
    /** A tap anywhere but the buttons: the countdown stops, so the user can change things. */
    fun pause()

    /** [step] of the countdown passed. */
    fun tick(step: Duration)

    /** The save button. */
    fun submit()
}

/**
 * The entry on the entry screen; [save] runs when the countdown ends or Save is pressed. [Page.Entry] is in [pages]
 * exactly while there is a draft, so no caller can open or close one without the other.
 */
class DraftCountdown(
    private val pages: MutableList<Page>,
    private val save: () -> Unit,
) : CountdownActions {
    private var held: EntryDraft? by mutableStateOf(null)

    var draft: EntryDraft?
        get() = held
        internal set(value) {
            if (held == null && value != null) pages += Page.Entry
            if (held != null && value == null) pages -= Page.Entry
            held = value
        }

    /** Changes the draft; any change but the countdown's own ticks pauses it. */
    fun edit(change: (EntryDraft) -> EntryDraft) {
        val d = draft ?: return
        draft = change(d).let { it.copy(autoSave = it.autoSave.pause()) }
    }

    override fun pause() = edit { it }

    override fun tick(step: Duration) = step { it.advance(step) }

    override fun submit() = step { it.submit() }

    /** The app went to the background: a draft still counting down saves at once. */
    fun leaveApp() = step { it.leaveApp() }

    private fun step(next: (AutoSave) -> AutoSave) {
        val d = draft?.takeIf { it.timeChosen } ?: return
        val stepped = d.copy(autoSave = next(d.autoSave))
        draft = stepped
        if (stepped.autoSave.saved) save()
    }
}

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
 * The entry screen's foot: the hint, Submit (Save when editing), whose fill shows the countdown once the entry
 * has its time, and Delete under it when editing, which asks first about the entry as it is stored.
 */
@Composable
internal fun CountdownArea(
    draft: EntryDraft,
    entryDay: (EntryType, Instant, Place) -> LocalDate,
    actions: EntryActions,
    countdown: CountdownActions,
) {
    val p = LocalPalette.current
    val autoSave = draft.autoSave
    val enabled = draft.timeChosen
    CountdownTicker(autoSave.running && enabled, countdown::tick)
    // A Back gesture held over the page pauses it, so it cannot save what letting go of Back cancels.
    val back = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    LaunchedEffect(back, countdown) { back?.transitionState?.collect { if (it is InProgress) countdown.pause() } }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        val hint =
            when {
                !draft.timeChosen -> stringResource(Res.string.hint_needs_time)
                draft.editing != null || autoSave.total == null -> ""
                autoSave.running -> stringResource(Res.string.hint_counting)
                else -> stringResource(Res.string.hint_paused)
            }
        Hint(hint, align = TextAlign.Center)
        val seconds = autoSave.secondsShown
        val label =
            when {
                seconds != null && enabled -> stringResource(Res.string.submit_seconds, seconds.toString())
                draft.editing != null -> stringResource(Res.string.entry_save)
                else -> stringResource(Res.string.submit)
            }
        val colors = p.fillColors(draft.type)
        Box(
            Modifier
                .fillMaxWidth()
                .height(Sizes.Button)
                .clip(CircleShape)
                .background(color(colors.fill).copy(alpha = if (enabled) 1f else 0.4f))
                .press(countdown::submit, enabled = enabled),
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
                label,
                color = color(colors.onFill),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
        draft.editing?.let { stored ->
            val delete = stringResource(Res.string.entry_delete)
            val ask =
                askFirst<StoredEntry>(
                    stringResource(Res.string.delete_title),
                    delete,
                    {
                        entryLines(it.type, entryDay(it.type, it.at, it.place)) +
                            stringResource(Res.string.delete_note)
                    },
                ) { actions.deleteEditing() }
            QuietButton(delete, { ask(stored) }, tint = color(p.textMuted))
        }
    }
}

private const val TICK_MS = 100L
