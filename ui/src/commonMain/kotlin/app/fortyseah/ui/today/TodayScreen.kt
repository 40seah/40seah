package app.fortyseah.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceIn
import app.fortyseah.data.BedikahSlot
import app.fortyseah.ui.JustSaved
import app.fortyseah.ui.TodayState
import app.fortyseah.ui.extras.Celebration
import app.fortyseah.ui.extras.SecretCountdown
import app.fortyseah.ui.extras.celebrationAllowed
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.Ring
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.model.Tone
import app.fortyseah.ui.model.day
import app.fortyseah.ui.model.tone
import app.fortyseah.ui.parts.ChipsBlock
import app.fortyseah.ui.parts.FillOrScroll
import app.fortyseah.ui.parts.IconAction
import app.fortyseah.ui.parts.LinkLine
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.RoundButton
import app.fortyseah.ui.parts.UndoBar
import app.fortyseah.ui.parts.holdOrTap
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.bedikah_week
import app.fortyseah.ui.res.location_allow
import app.fortyseah.ui.res.location_needed
import app.fortyseah.ui.res.settings_notifications
import app.fortyseah.ui.res.shailos_open
import app.fortyseah.ui.res.show_day
import app.fortyseah.ui.res.status_permitted
import app.fortyseah.ui.res.status_permitted_for
import app.fortyseah.ui.res.status_separated
import app.fortyseah.ui.text.RecentNotifications
import app.fortyseah.ui.text.dateLineText
import app.fortyseah.ui.text.hebrewDateText
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.text.weekdayText
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.WholeWords
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.theme.motion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** [state] is null with no place to work out times for yet; the button still records a sighting. */
@Composable
fun TodayScreen(
    state: TodayState?,
    onPress: (Action) -> Unit,
    canRequestLocation: Boolean,
    onRequestLocation: () -> Unit,
    justSaved: JustSaved?,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
    openShailahs: Int = 0,
    onOpenShailahs: () -> Unit = {},
    onShowDay: (LocalDate) -> Unit = {},
    onTick: (BedikahTick) -> Unit = {},
    onWeek: () -> Unit = {},
    pastPeriodsOffer: Boolean = false,
    onAddPastPeriods: () -> Unit = {},
    onDismissOffer: () -> Unit = {},
    notifications: (suspend () -> RecentNotifications)? = null,
) {
    val p = LocalPalette.current
    // The hidden countdown: hold an empty spot for five seconds, then tap it down to the celebration.
    val allowed = celebrationAllowed(state?.view)
    val countdown = remember { SecretCountdown() }
    var celebrating by remember { mutableStateOf(false) }
    LaunchedEffect(allowed, countdown.left) {
        if (!allowed) countdown.reset()
        if (countdown.left != null) {
            delay(SecretCountdown.IDLE_MILLIS)
            countdown.reset()
        }
    }
    Box(
        modifier.fillMaxSize().holdOrTap(
            SecretCountdown.HOLD_MILLIS,
            onHold = { if (allowed) countdown.arm() },
            onTap = { if (allowed && countdown.tap()) celebrating = true },
        ),
    ) {
        val action = state?.view?.action ?: Action.SIGHTING
        FillOrScroll(
            floor = Sizes.SmallRoundButton,
            top = {
                DateLine(state, openShailahs, onOpenShailahs, notifications.takeIf { state != null })
                if (pastPeriodsOffer) PastPeriodsOffer(onAddPastPeriods, onDismissOffer)
            },
            above = { StatusWord(state?.view) },
            below = {
                StatusLines(state, canRequestLocation, onRequestLocation, onShowDay, onTick, onWeek)
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            BoxWithConstraints {
                RoundButton(
                    action = action,
                    label = typeName(action.type),
                    ring = state?.view?.ring ?: Ring.Countdown(1f),
                    onClick = { onPress(action) },
                    modifier = Modifier.statusGlow(state?.view?.tone),
                    diameter = minOf(maxWidth, maxHeight).coerceIn(Sizes.SmallRoundButton, Sizes.RoundButton),
                )
            }
        }
        if (justSaved != null) UndoBar(justSaved, onUndo)
        countdown.left?.let {
            Text(
                it.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = color(p.textMuted),
                modifier = Modifier.align(Alignment.TopEnd).padding(Space.Section),
            )
        }
        if (celebrating) Celebration(onFinished = { celebrating = false })
    }
}

/**
 * The date, and at the other end the open-shailos line and the notifications card's bell, on a line under the date
 * when they do not fit beside it; the row is as tall with or without them.
 */
@Composable
private fun DateLine(
    state: TodayState?,
    openShailahs: Int,
    onOpenShailahs: () -> Unit,
    notifications: (suspend () -> RecentNotifications)?,
) = FlowRow(
    Modifier
        .fillMaxWidth()
        .padding(start = Space.Section, end = Space.Page, top = Space.Medium)
        .heightIn(min = Sizes.Touch),
    horizontalArrangement = Arrangement.SpaceBetween,
    itemVerticalAlignment = Alignment.CenterVertically,
) {
    Text(
        state?.let { dateLineText(weekdayText(it.weekday), hebrewDateText(it.hebrewDate)) } ?: "",
        style = MaterialTheme.typography.bodyMedium,
        color = color(LocalPalette.current.textMuted),
        modifier = Modifier.padding(end = Space.Medium),
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.Medium)) {
        if (openShailahs > 0) {
            LinkLine(
                pluralStringResource(Res.plurals.shailos_open, openShailahs, openShailahs.toString()),
                onOpenShailahs,
                strong = true,
            )
        }
        if (notifications != null) {
            // Worked out on the tap, not every minute, and opened once it is.
            val scope = rememberCoroutineScope()
            var shown by remember { mutableStateOf<RecentNotifications?>(null) }
            IconAction(LineIcon.BELL, stringResource(Res.string.settings_notifications), {
                scope.launch { shown = notifications() }
            })
            shown?.let { NotificationsCard(it) { shown = null } }
        }
    }
}

/** The lines under the round button and the bedikah chips, or, with no place yet, the ask for one. */
@Composable
private fun StatusLines(
    state: TodayState?,
    canRequestLocation: Boolean,
    onRequestLocation: () -> Unit,
    onShowDay: (LocalDate) -> Unit,
    onTick: (BedikahTick) -> Unit,
    onWeek: () -> Unit,
) = Column(
    Modifier.padding(top = Space.End, start = Space.Section, end = Space.Section).heightIn(min = Sizes.Touch),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(Space.Tight),
) {
    if (state == null) {
        Text(
            stringResource(Res.string.location_needed),
            style = MaterialTheme.typography.bodySmall,
            color = color(LocalPalette.current.textMuted),
            textAlign = TextAlign.Center,
        )
        if (canRequestLocation) QuietButton(stringResource(Res.string.location_allow), onRequestLocation)
    } else {
        val tz = state.place.timeZone
        state.view.lines.forEachIndexed { i, line ->
            LinkLine(
                statusText(line, tz),
                line.day(tz)?.let { day -> { onShowDay(day) } },
                strong = i == 0,
                label = stringResource(Res.string.show_day),
            )
        }
        if (state.ticks.isNotEmpty()) {
            ChipsBlock(null, choices = false, centered = true) {
                state.ticks.forEach { BedikahChip(it) { onTick(it) } }
            }
            // The week sheet is for the seven days' bedikos, not the one after an onah.
            if (state.ticks.none { it.slot == BedikahSlot.AfterOnah }) {
                LinkLine(stringResource(Res.string.bedikah_week), onWeek)
            }
        }
    }
}

/**
 * Permitted and separated differ in shape as well as colour, for anyone who cannot tell crimson from green. Empty,
 * keeping its height, until there is a place.
 */
@Composable
private fun StatusWord(view: TodayView?) {
    val p = LocalPalette.current
    val tone = view?.tone
    val ink = toneColor(color(p.tone(tone ?: Tone.PERMITTED).text))
    val permitted = tone == Tone.PERMITTED
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.Tight),
        modifier =
            Modifier.padding(bottom = Space.Page, start = Space.Section, end = Space.Section).semantics(
                mergeDescendants = true,
            ) {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Small),
        ) {
            if (permitted) LineIconView(LineIcon.CHECK, ink, size = Sizes.StatusMark)
            WholeWords(
                when (tone) {
                    null -> {
                        ""
                    }

                    Tone.PERMITTED -> {
                        stringResource(Res.string.status_permitted)
                    }

                    Tone.NIDDAH, Tone.SEVEN_DAYS, Tone.ONAH, Tone.SHAILAH_HELD -> {
                        stringResource(Res.string.status_separated)
                    }
                },
                MaterialTheme.typography.displaySmall,
                ink,
            )
        }
        val days = view?.permittedDays
        if (permitted && days != null) {
            Text(
                pluralStringResource(Res.plurals.status_permitted_for, days, days.toString()),
                style = MaterialTheme.typography.titleMedium,
                color = ink,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * A soft wash of the day's calendar tint behind the round button and past its ring, so the reason for being
 * separated reads from the corner of an eye, before any word is read. None when permitted or not known.
 */
@Composable
private fun Modifier.statusGlow(tone: Tone?): Modifier {
    val p = LocalPalette.current
    val glow =
        toneColor(tone?.let { p.tone(it).glow }?.let { color(it).copy(alpha = GLOW_STRENGTH) } ?: Color.Transparent)
    return drawBehind {
        drawCircle(
            Brush.radialGradient(
                0f to glow,
                GLOW_SOLID to glow,
                1f to glow.copy(alpha = 0f),
                radius = size.minDimension * GLOW_REACH,
            ),
            radius = size.minDimension * GLOW_REACH,
        )
    }
}

/** How far the glow reaches, as a share of the button's size: past the ring, faded out before a phone's edges. */
private const val GLOW_REACH = 0.7f

/** The glow is full strength out to just inside the ring, then fades. */
private const val GLOW_SOLID = 0.5f

/** Light enough that the ring's track, which is the same tint, still shows on it. */
private const val GLOW_STRENGTH = 0.55f

/** Moves to [target] as the status changes; at once when motion is reduced. */
@Composable
private fun toneColor(target: Color): Color =
    animateColorAsState(
        target,
        motion(MaterialTheme.motionScheme.slowEffectsSpec()),
    ).value
