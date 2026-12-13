package app.fortyseah.ui.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.AnswerDraft
import app.fortyseah.ui.JustSaved
import app.fortyseah.ui.model.StatusLine
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_confirm
import app.fortyseah.ui.res.answer_effect_niddah
import app.fortyseah.ui.res.answer_effect_ok
import app.fortyseah.ui.res.answer_effect_pending
import app.fortyseah.ui.res.answer_not_yet
import app.fortyseah.ui.res.answer_note
import app.fortyseah.ui.res.answer_note_hint
import app.fortyseah.ui.res.answer_ok_continue
import app.fortyseah.ui.res.cancel
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_paused
import app.fortyseah.ui.res.save
import app.fortyseah.ui.res.shailah_next
import app.fortyseah.ui.res.shailah_previous
import app.fortyseah.ui.res.shailah_title
import app.fortyseah.ui.res.shailah_when
import app.fortyseah.ui.res.shailos_none
import app.fortyseah.ui.res.shailos_title
import app.fortyseah.ui.res.submit_seconds
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.kindName
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.today.UndoBar
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Instant

/** What the shailah card can do; the model behind it makes every change. */
interface AnswerActions {
    fun pick(outcome: ShailahOutcome)

    fun note(text: String)

    fun pause()

    fun tick(step: Duration)

    fun submit()

    /** "Not yet": closes the card and saves nothing. */
    fun notYet()

    /** To the next (1) or previous (-1) open shailah. */
    fun move(step: Int)
}

/**
 * What an answer would change, in a line or two: "Counts as a sighting at 9:05 AM" and the new status from the
 * engine's [preview], "Nothing changes", or that it waits for the rav. Shown on the entry screen, the shailah
 * card and the open-shailos list's Niddah sheet.
 */
@Composable
internal fun answerEffect(
    outcome: ShailahOutcome,
    at: Instant,
    tz: TimeZone,
    preview: TodayView?,
): List<String> =
    when (outcome) {
        ShailahOutcome.PENDING -> {
            listOf(stringResource(Res.string.answer_effect_pending))
        }

        ShailahOutcome.CONTINUE -> {
            listOf(stringResource(Res.string.answer_effect_ok))
        }

        ShailahOutcome.NIDDAH -> {
            // Other shailahs still open are not this answer's doing.
            listOf(stringResource(Res.string.answer_effect_niddah, timeText(at, tz))) +
                preview
                    ?.lines
                    .orEmpty()
                    .filter { it != StatusLine.ShailahPending }
                    .map { statusText(it, tz) }
        }
    }

/**
 * The shailah card (spec, "Shailah card"): when it was asked, OK · continue or Niddah with what each changes, and
 * an optional note on the answer. Picking an answer starts the countdown; "Not yet" closes it. Opened from the
 * open-shailos list, arrows beside the date and a sideways swipe move to the previous or next open shailah.
 */
@Composable
fun ShailahCard(
    draft: AnswerDraft,
    hasPrevious: Boolean,
    hasNext: Boolean,
    preview: (ShailahOutcome) -> TodayView?,
    actions: AnswerActions,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val shailah = draft.shailah
    val tz = shailah.place.timeZone
    CountdownTicker(draft.autoSave.running && draft.complete, actions::tick)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val quiet = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxSize()
            .background(color(p.background))
            .clickable(interactionSource = quiet, indication = null) { actions.pause() }
            .safeDrawingPadding()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp)
            .then(if (draft.fromList) Modifier.swipeToMove(rtl, actions::move) else Modifier),
    ) {
        SheetHeader(stringResource(Res.string.shailah_title), actions::notYet)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (draft.fromList) {
                    Arrow(
                        Res.string.shailah_previous,
                        back = true,
                        enabled = hasPrevious,
                    ) { actions.move(-1) }
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        shortDateText(shailah.at, tz),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    val time = timeText(shailah.at, tz)
                    Text(
                        shailah.shailahKind?.let {
                            stringResource(
                                Res.string.shailah_when,
                                time,
                                kindName(it),
                            )
                        } ?: time,
                        style = MaterialTheme.typography.bodySmall,
                        color = color(p.textMuted),
                        textAlign = TextAlign.Center,
                    )
                }
                if (draft.fromList) Arrow(Res.string.shailah_next, back = false, enabled = hasNext) { actions.move(1) }
            }
            // An answer saved before can also go back to waiting for the rav.
            val choices =
                listOf(ShailahOutcome.CONTINUE, ShailahOutcome.NIDDAH) +
                    listOfNotNull(ShailahOutcome.PENDING.takeIf { shailah.shailahOutcome != ShailahOutcome.PENDING })
            choices.forEach { outcome ->
                val effect = answerEffect(outcome, shailah.at, tz, remember(shailah, outcome) { preview(outcome) })
                AnswerChoice(
                    label =
                        if (outcome == ShailahOutcome.CONTINUE) {
                            stringResource(Res.string.answer_ok_continue)
                        } else {
                            answerName(outcome)
                        },
                    lines = effect,
                    selected = outcome == draft.outcome,
                ) { actions.pick(outcome) }
            }
            OutlinedTextField(
                value = draft.note,
                onValueChange = actions::note,
                label = { Text(stringResource(Res.string.answer_note)) },
                placeholder = { Text(stringResource(Res.string.answer_note_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (draft.autoSave.total != null) {
                Text(
                    stringResource(if (draft.autoSave.running) Res.string.hint_counting else Res.string.hint_paused),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                    color = color(p.textMuted),
                    textAlign = TextAlign.Center,
                )
            }
            val seconds = draft.autoSave.secondsShown
            CountdownButton(
                label =
                    if (seconds != null) {
                        stringResource(Res.string.submit_seconds, seconds.toString())
                    } else {
                        stringResource(Res.string.save)
                    },
                tint = p.shailah,
                enabled = draft.complete,
                progress = draft.autoSave.progress,
                onClick = actions::submit,
            )
            TextButton(onClick = actions::notYet, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.answer_not_yet), color = color(p.textMuted))
            }
        }
    }
}

/** One answer on the card, with what it would change under it. */
@Composable
private fun AnswerChoice(
    label: String,
    lines: List<String>,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Surface(
        color = color(p.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, color(if (selected) p.shailah else p.border)),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.RadioButton, onClick = onClick)
                .semantics { this.selected = selected },
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
            lines.forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, color = color(p.textMuted))
            }
        }
    }
}

/** A round arrow beside the card's date. [back] points toward the start of the line. */
@Composable
private fun Arrow(
    description: org.jetbrains.compose.resources.StringResource,
    back: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val label = stringResource(description)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val ink = color(if (enabled) p.text else p.textDisabled)
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) {
            // A chevron pointing left when it goes toward the left of the screen.
            val left = back != rtl
            val tip = if (left) size.width * 0.3f else size.width * 0.7f
            val tail = if (left) size.width * 0.7f else size.width * 0.3f
            val stroke = 2.dp.toPx()
            drawLine(ink, Offset(tail, 0f), Offset(tip, size.height / 2), stroke, StrokeCap.Round)
            drawLine(ink, Offset(tip, size.height / 2), Offset(tail, size.height), stroke, StrokeCap.Round)
        }
    }
}

/** A sideways swipe moves to the next shailah (toward the start of the line, as a page turns) or back. */
private fun Modifier.swipeToMove(
    rtl: Boolean,
    onMove: (Int) -> Unit,
): Modifier =
    pointerInput(rtl) {
        val threshold = 72.dp.toPx()
        var drag = 0f
        detectHorizontalDragGestures(
            onDragStart = { drag = 0f },
            onDragEnd = {
                val forward = if (rtl) drag > threshold else drag < -threshold
                val back = if (rtl) drag < -threshold else drag > threshold
                if (forward) {
                    onMove(1)
                } else if (back) {
                    onMove(-1)
                }
            },
        ) { _, amount -> drag += amount }
    }

/**
 * The open-shailos list (spec, "Open-shailos list"): like an inbox, oldest first. A swipe toward the end of the
 * line answers OK at once, with Undo; a swipe toward the start asks first, showing what Niddah would change.
 * Tapping a row opens its card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShailahListScreen(
    shailahs: List<StoredEntry>,
    preview: (String, ShailahOutcome) -> TodayView?,
    onOpen: (String) -> Unit,
    onAnswer: (String, ShailahOutcome) -> Unit,
    onClose: () -> Unit,
    justSaved: JustSaved?,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    var confirming by remember { mutableStateOf<StoredEntry?>(null) }
    Box(modifier.fillMaxSize().background(color(p.background))) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
        ) {
            SheetHeader(stringResource(Res.string.shailos_title), onClose)
            if (shailahs.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(Res.string.shailos_none),
                        style = MaterialTheme.typography.bodyLarge,
                        color = color(p.textMuted),
                    )
                }
            } else {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shailahs.forEach { shailah ->
                        androidx.compose.runtime.key(shailah.id) {
                            ShailahRow(
                                shailah = shailah,
                                onOpen = { onOpen(shailah.id) },
                                onOk = { onAnswer(shailah.id, ShailahOutcome.CONTINUE) },
                                onNiddah = { confirming = shailah },
                            )
                        }
                    }
                }
            }
        }
        if (justSaved != null) {
            UndoBar(justSaved, onUndo, Modifier.align(Alignment.BottomCenter).padding(20.dp))
        }
    }
    confirming?.let { shailah ->
        val tz = shailah.place.timeZone
        ModalBottomSheet(onDismissRequest = { confirming = null }, containerColor = color(p.surface)) {
            Column(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(answerName(ShailahOutcome.NIDDAH), style = MaterialTheme.typography.titleSmall)
                val effect = remember(shailah) { preview(shailah.id, ShailahOutcome.NIDDAH) }
                answerEffect(ShailahOutcome.NIDDAH, shailah.at, tz, effect).forEach {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = color(p.textMuted))
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { confirming = null }) { Text(stringResource(Res.string.cancel)) }
                    TextButton(onClick = {
                        confirming = null
                        onAnswer(shailah.id, ShailahOutcome.NIDDAH)
                    }) { Text(stringResource(Res.string.answer_confirm), color = color(p.sighting)) }
                }
            }
        }
    }
}

/** One open shailah: its date, time and kind. Follows a sideways drag, and answers when let go far enough. */
@Composable
private fun ShailahRow(
    shailah: StoredEntry,
    onOpen: () -> Unit,
    onOk: () -> Unit,
    onNiddah: () -> Unit,
) {
    val p = LocalPalette.current
    val tz = shailah.place.timeZone
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var drag by remember { mutableFloatStateOf(0f) }
    val ok = answerName(ShailahOutcome.CONTINUE)
    val niddah = answerName(ShailahOutcome.NIDDAH)
    // Toward the end of the line is OK (right in English, left in Hebrew and Yiddish).
    val towardEnd = if (rtl) drag < 0 else drag > 0
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                color(
                    if (drag == 0f) {
                        p.surface
                    } else if (towardEnd) {
                        p.mikvah
                    } else {
                        p.sighting
                    },
                ),
            ),
    ) {
        if (drag != 0f) {
            Text(
                if (towardEnd) ok else niddah,
                color = color(if (towardEnd) p.onMikvah else p.onSighting),
                style = MaterialTheme.typography.labelLarge,
                modifier =
                    Modifier
                        .align(if (towardEnd) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 20.dp),
            )
        }
        Surface(
            color = color(p.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, color(p.border)),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(drag.roundToInt(), 0) }
                    .pointerInput(shailah.id, rtl) {
                        val threshold = 96.dp.toPx()
                        detectHorizontalDragGestures(
                            onDragStart = { drag = 0f },
                            onDragCancel = { drag = 0f },
                            onDragEnd = {
                                val end = if (rtl) -drag else drag
                                drag = 0f
                                if (end > threshold) {
                                    onOk()
                                } else if (end < -threshold) {
                                    onNiddah()
                                }
                            },
                        ) { _, amount -> drag += amount }
                    }.clickable(role = Role.Button, onClick = onOpen)
                    .semantics {
                        customActions =
                            listOf(
                                CustomAccessibilityAction(ok) {
                                    onOk()
                                    true
                                },
                                CustomAccessibilityAction(niddah) {
                                    onNiddah()
                                    true
                                },
                            )
                    },
        ) {
            Row(
                Modifier.heightIn(min = 64.dp).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(
                            Res.string.shailah_when,
                            shortDateText(shailah.at, tz),
                            timeText(shailah.at, tz),
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    shailah.shailahKind?.let {
                        Text(kindName(it), style = MaterialTheme.typography.bodySmall, color = color(p.textMuted))
                    }
                }
            }
        }
    }
}
