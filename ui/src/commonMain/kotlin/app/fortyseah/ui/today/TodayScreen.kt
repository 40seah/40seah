package app.fortyseah.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.data.BedikahSlot
import app.fortyseah.ui.JustSaved
import app.fortyseah.ui.TodayState
import app.fortyseah.ui.entry.ShailahPill
import app.fortyseah.ui.extras.Celebration
import app.fortyseah.ui.extras.LocalReduceMotion
import app.fortyseah.ui.extras.SecretCountdown
import app.fortyseah.ui.extras.celebrationAllowed
import app.fortyseah.ui.extras.holdOrTap
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.Ring
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.model.Tone
import app.fortyseah.ui.model.day
import app.fortyseah.ui.parts.ChipsBlock
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answered_line
import app.fortyseah.ui.res.bedikah_week
import app.fortyseah.ui.res.date_line
import app.fortyseah.ui.res.deleted_line
import app.fortyseah.ui.res.location_allow
import app.fortyseah.ui.res.location_needed
import app.fortyseah.ui.res.open_shailah
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.res.saved_line
import app.fortyseah.ui.res.shailos_open
import app.fortyseah.ui.res.show_day
import app.fortyseah.ui.res.status_pending
import app.fortyseah.ui.res.status_permitted
import app.fortyseah.ui.res.status_permitted_for
import app.fortyseah.ui.res.status_separated
import app.fortyseah.ui.res.undo
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.hebrewDateText
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.text.weekdayText
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Today screen: a small date line, the status word, the round button with its status ring (and a glow when
 * separated), and at most two lines of detail.
 * [state] is null when there is no place yet to work out times for; the button still records a sighting.
 */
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
        Column(Modifier.fillMaxSize()) {
            // The date, and the open-shailos chip in line with it at the other end. The row keeps the chip's
            // height with or without it, so the date never moves.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = Space.Section, end = Space.Page, top = Space.Medium)
                    .heightIn(min = Sizes.Touch),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.Medium),
            ) {
                Text(
                    state?.let {
                        stringResource(Res.string.date_line, weekdayText(it.weekday), hebrewDateText(it.hebrewDate))
                    } ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = color(p.textMuted),
                    modifier = Modifier.weight(1f),
                )
                if (openShailahs > 0) {
                    ShailahPill(
                        pluralStringResource(Res.plurals.shailos_open, openShailahs, openShailahs.toString()),
                        filled = true,
                        onClick = onOpenShailahs,
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.End, Alignment.CenterVertically),
            ) {
                val action = state?.view?.action ?: Action.SIGHTING
                val label = typeName(action.type)
                val tone = state?.view?.tone
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.Page),
                ) {
                    StatusWord(state?.view)
                    RoundButton(
                        action = action,
                        label = label,
                        description =
                            if (action == Action.SHAILAH) {
                                stringResource(Res.string.open_shailah)
                            } else {
                                stringResource(Res.string.record_action, label)
                            },
                        ring = state?.view?.ring ?: Ring.Countdown(1f),
                        onClick = { onPress(action) },
                        modifier = Modifier.statusGlow(tone),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.Tight),
                    modifier = Modifier.padding(horizontal = Space.Section).heightIn(min = Sizes.Touch),
                ) {
                    if (state == null) {
                        Text(
                            stringResource(Res.string.location_needed),
                            style = MaterialTheme.typography.bodySmall,
                            color = color(p.textMuted),
                            textAlign = TextAlign.Center,
                        )
                        if (canRequestLocation) {
                            QuietButton(stringResource(Res.string.location_allow), onRequestLocation)
                        }
                    } else {
                        val tz = state.place.timeZone
                        state.view.lines.forEachIndexed { i, line ->
                            StatusLineText(statusText(line, tz), first = i == 0, line.day(tz), onShowDay)
                        }
                        if (state.ticks.isNotEmpty()) {
                            ChipsBlock(null, choices = false, centered = true) {
                                state.ticks.forEach { BedikahChip(it, state.bedikosPerDay) { onTick(it) } }
                            }
                            // The week sheet is for the seven days' bedikos, not the one after an onah.
                            if (state.ticks.none { it.slot == BedikahSlot.AfterOnah }) {
                                QuietButton(stringResource(Res.string.bedikah_week), onWeek)
                            }
                        }
                    }
                }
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
 * One line of detail under the button. A line that names a day ahead (the hefsek, mikvah night, the next onah)
 * opens that day in the calendar when tapped, with a small chevron to show it can be.
 */
@Composable
private fun StatusLineText(
    text: String,
    first: Boolean,
    day: LocalDate?,
    onShowDay: (LocalDate) -> Unit,
) {
    val p = LocalPalette.current
    val ink = color(if (first) p.text else p.textMuted)
    val style = MaterialTheme.typography.run { if (first) bodyMedium else bodySmall }
    if (day == null) {
        Text(text, style = style, color = ink, textAlign = TextAlign.Center)
        return
    }
    val label = stringResource(Res.string.show_day)
    Row(
        Modifier
            .clip(RoundedCornerShape(Corner.Small))
            .clickable(role = Role.Button, onClickLabel = label) { onShowDay(day) }
            .heightIn(min = Sizes.Touch)
            .padding(horizontal = Space.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.Tight),
    ) {
        Text(text, style = style, color = ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f, false))
        LineIconView(LineIcon.FORWARD, color(p.textMuted), size = Sizes.InlineIcon)
    }
}

/**
 * The answer to the question the screen is opened for, large, in the color of the status. Permitted has a check
 * mark and, when an onah is due a day or more from now, how many days are left; separated is the word alone, and
 * the glow behind the button tells why. While a shailah asked when permitted waits, it says so, in neutral slate.
 * Permitted and separated differ in shape as well as color, for anyone who cannot tell crimson from green. Empty, with its height kept, until there is a place to work it out for.
 */
@Composable
private fun StatusWord(view: TodayView?) {
    val p = LocalPalette.current
    val tone = view?.tone
    val ink by animateColorAsState(
        color(p.tone(tone ?: Tone.PERMITTED).text),
        if (LocalReduceMotion.current) snap() else tween(TONE_CHANGE_MILLIS),
    )
    val permitted = tone == Tone.PERMITTED
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.Tight),
        modifier =
            Modifier.padding(horizontal = Space.Section).semantics(mergeDescendants = true) {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Small),
        ) {
            if (permitted) LineIconView(LineIcon.CHECK, ink, size = Sizes.StatusMark)
            Text(
                when (tone) {
                    null -> {
                        ""
                    }

                    Tone.PERMITTED -> {
                        stringResource(Res.string.status_permitted)
                    }

                    Tone.PENDING -> {
                        stringResource(Res.string.status_pending)
                    }

                    Tone.NIDDAH, Tone.SEVEN_DAYS, Tone.ONAH, Tone.SHAILAH_HELD -> {
                        stringResource(Res.string.status_separated)
                    }
                },
                style = MaterialTheme.typography.displaySmall,
                color = ink,
                textAlign = TextAlign.Center,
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
    val glow by animateColorAsState(
        tone?.let { p.tone(it).glow }?.let { color(it).copy(alpha = GLOW_STRENGTH) } ?: Color.Transparent,
        if (LocalReduceMotion.current) snap() else tween(TONE_CHANGE_MILLIS),
    )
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

private const val TONE_CHANGE_MILLIS = 600

/** "Sighting · 2:14 PM   Undo" along the foot of the screen, for about 10 seconds after an entry saves. */
@Composable
fun BoxScope.UndoBar(
    saved: JustSaved,
    onUndo: () -> Unit,
) {
    val p = LocalPalette.current
    Snackbar(
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .padding(Space.Page)
                .semantics { liveRegion = LiveRegionMode.Polite },
        action = { QuietButton(stringResource(Res.string.undo), onUndo, tint = color(p.snackbarAction)) },
        shape = RoundedCornerShape(Corner.Card),
        containerColor = color(p.snackbar),
        contentColor = color(p.onSnackbar),
    ) {
        val answered = saved.answered
        val what = typeName(saved.entry.type)
        val time = timeText(saved.entry.at, saved.entry.place.timeZone)
        Text(
            if (answered != null) {
                stringResource(Res.string.answered_line, what, time, answerName(answered.saved))
            } else {
                stringResource(if (saved.deleted) Res.string.deleted_line else Res.string.saved_line, what, time)
            },
        )
    }
}
