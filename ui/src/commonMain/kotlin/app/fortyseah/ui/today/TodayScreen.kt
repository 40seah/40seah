package app.fortyseah.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.fortyseah.ui.JustSaved
import app.fortyseah.ui.TodayState
import app.fortyseah.ui.entry.ShailahPill
import app.fortyseah.ui.extras.Celebration
import app.fortyseah.ui.extras.LocalReduceMotion
import app.fortyseah.ui.extras.SecretCountdown
import app.fortyseah.ui.extras.celebrationAllowed
import app.fortyseah.ui.extras.holdOrTap
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.Ring
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.model.Tone
import app.fortyseah.ui.model.day
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answered_line
import app.fortyseah.ui.res.date_line
import app.fortyseah.ui.res.deleted_line
import app.fortyseah.ui.res.location_allow
import app.fortyseah.ui.res.location_needed
import app.fortyseah.ui.res.open_shailah
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.res.saved_line
import app.fortyseah.ui.res.shailos_open
import app.fortyseah.ui.res.show_day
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
import app.fortyseah.ui.theme.LocalPalette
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
                Modifier.fillMaxWidth().padding(start = 28.dp, end = 20.dp, top = 14.dp).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
            ) {
                val action = state?.view?.action ?: Action.SIGHTING
                val label = typeName(action.type)
                val tone = state?.view?.tone
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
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
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 28.dp).heightIn(min = 48.dp),
                ) {
                    if (state == null) {
                        Text(
                            stringResource(Res.string.location_needed),
                            style = MaterialTheme.typography.bodySmall,
                            color = color(p.textMuted),
                            textAlign = TextAlign.Center,
                        )
                        if (canRequestLocation) {
                            TextButton(onClick = onRequestLocation) { Text(stringResource(Res.string.location_allow)) }
                        }
                    } else {
                        val tz = state.place.timeZone
                        state.view.lines.forEachIndexed { i, line ->
                            StatusLineText(statusText(line, tz), first = i == 0, line.day(tz), onShowDay)
                        }
                    }
                }
            }
        }
        if (justSaved != null) {
            UndoBar(justSaved, onUndo, Modifier.align(Alignment.BottomCenter).padding(20.dp))
        }
        countdown.left?.let {
            Text(
                it.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = color(p.textMuted),
                modifier = Modifier.align(Alignment.TopEnd).padding(28.dp),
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
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClickLabel = label) { onShowDay(day) }
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text, style = style, color = ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f, false))
        Chevron(color(p.textMuted), Modifier.size(12.dp))
    }
}

/** A small chevron pointing forward in the reading direction. Decoration: the line's click label says it. */
@Composable
private fun Chevron(
    ink: Color,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
        val w = size.minDimension
        val path =
            Path().apply {
                moveTo(w * 0.35f, w * 0.2f)
                lineTo(w * 0.65f, w * 0.5f)
                lineTo(w * 0.35f, w * 0.8f)
            }
        drawPath(path, ink, style = Stroke(w * CHEVRON_STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private const val CHEVRON_STROKE = 0.14f

/**
 * The answer to the question the screen is opened for, large, in the color of the status. Permitted has a check
 * mark and, when an onah is due a day or more from now, how many days are left; separated is the word alone, and
 * the glow behind the button tells why. Permitted and separated differ in shape as well as color, for anyone who
 * cannot tell crimson from green. Empty, with its height kept, until there is a place to work it out for.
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
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
            Modifier.padding(horizontal = 28.dp).semantics(mergeDescendants = true) {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.heightIn(min = 40.dp),
        ) {
            if (permitted) CheckMark(ink, Modifier.size(28.dp))
            Text(
                when (tone) {
                    null -> ""
                    Tone.PERMITTED -> stringResource(Res.string.status_permitted)
                    else -> stringResource(Res.string.status_separated)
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

/** A check mark in a circle, drawn in [ink]. Decoration: the word beside it says the same. */
@Composable
private fun CheckMark(
    ink: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.minDimension
        val stroke = w * CHECK_STROKE
        drawCircle(ink, radius = (w - stroke) / 2, style = Stroke(stroke))
        val tick =
            Path().apply {
                moveTo(w * 0.30f, w * 0.52f)
                lineTo(w * 0.44f, w * 0.66f)
                lineTo(w * 0.70f, w * 0.37f)
            }
        drawPath(tick, ink, style = Stroke(stroke * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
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

private const val CHECK_STROKE = 0.09f

private const val TONE_CHANGE_MILLIS = 600

/** "Sighting · 2:14 PM   Undo", for about 10 seconds after an entry saves. */
@Composable
fun UndoBar(
    saved: JustSaved,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Surface(
        color = color(p.snackbar),
        contentColor = color(p.onSnackbar),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            Modifier.height(56.dp).padding(start = 18.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val answered = saved.answered
            Text(
                if (answered != null) {
                    stringResource(
                        Res.string.answered_line,
                        typeName(saved.type),
                        timeText(saved.at, saved.place.timeZone),
                        answerName(answered.saved),
                    )
                } else {
                    stringResource(
                        if (saved.deleted) Res.string.deleted_line else Res.string.saved_line,
                        typeName(saved.type),
                        timeText(saved.at, saved.place.timeZone),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.padding(4.dp))
            TextButton(onClick = onUndo) {
                Text(
                    stringResource(Res.string.undo),
                    color = color(p.snackbarAction),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
