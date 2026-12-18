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
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.Page
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.fill
import app.fortyseah.ui.model.onFill
import app.fortyseah.ui.parts.Hint
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.press
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_paused
import app.fortyseah.ui.res.submit_seconds
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.theme.layoutIsRtl
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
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

/** A draft with an auto-save countdown. */
interface Counting<D> {
    val autoSave: AutoSave

    /** Everything needed to save is there. */
    val complete: Boolean

    fun withAutoSave(autoSave: AutoSave): D
}

/**
 * The draft on a screen with a countdown; [save] runs when the countdown ends or Save is pressed. Its [page] is in
 * [pages] exactly while there is a draft, so no caller can open or close one without the other.
 */
class DraftCountdown<D : Counting<D>>(
    private val page: Page,
    private val pages: MutableList<Page>,
    private val save: () -> Unit,
) : CountdownActions {
    private var held: D? by mutableStateOf(null)

    var draft: D?
        get() = held
        internal set(value) {
            if (held == null && value != null) pages += page
            if (held != null && value == null) pages -= page
            held = value
        }

    /** Changes the draft; any change but the countdown's own ticks pauses it. */
    fun edit(change: (D) -> D) {
        val d = draft ?: return
        draft = change(d).let { it.withAutoSave(it.autoSave.pause()) }
    }

    override fun pause() = edit { it }

    override fun tick(step: Duration) = step { it.advance(step) }

    override fun submit() = step { it.submit() }

    /** The app went to the background: a draft still counting down saves at once. */
    fun leaveApp() = step { it.leaveApp() }

    private fun step(next: (AutoSave) -> AutoSave) {
        val d = draft?.takeIf { it.complete } ?: return
        val stepped = d.withAutoSave(next(d.autoSave))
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
 * The save button's fill shows the countdown, which runs only while [enabled]. [hint] defaults to the countdown's
 * own; a quiet [secondary] button goes under it.
 */
@Composable
internal fun CountdownArea(
    autoSave: AutoSave,
    type: EntryType,
    enabled: Boolean,
    idleLabel: String,
    actions: CountdownActions,
    hint: String? = countdownHint(autoSave),
    secondary: String? = null,
    onSecondary: () -> Unit = {},
) {
    val p = LocalPalette.current
    CountdownTicker(autoSave.running && enabled, actions::tick)
    // A Back gesture held over the page pauses it, so it cannot save what letting go of Back cancels.
    val back = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    LaunchedEffect(back, actions) { back?.transitionState?.collect { if (it is InProgress) actions.pause() } }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        Hint(hint.orEmpty(), align = TextAlign.Center)
        val seconds = autoSave.secondsShown
        val label =
            if (seconds != null && enabled) stringResource(Res.string.submit_seconds, seconds.toString()) else idleLabel
        Box(
            Modifier
                .fillMaxWidth()
                .height(Sizes.Button)
                .clip(CircleShape)
                .background(color(p.fill(type)).copy(alpha = if (enabled) 1f else 0.4f))
                .press(actions::submit, enabled = enabled),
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
                color = color(p.onFill(type)),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
        if (secondary != null) QuietButton(secondary, onSecondary, tint = color(p.textMuted))
    }
}

/** "Saving automatically · tap anywhere to edit" while counting, "Paused…" after a tap; null when auto-save is off. */
@Composable
internal fun countdownHint(autoSave: AutoSave): String? =
    when {
        autoSave.total == null -> null
        autoSave.running -> stringResource(Res.string.hint_counting)
        else -> stringResource(Res.string.hint_paused)
    }

private const val TICK_MS = 100L
