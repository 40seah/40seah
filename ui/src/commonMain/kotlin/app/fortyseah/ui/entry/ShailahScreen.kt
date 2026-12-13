package app.fortyseah.ui.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.AnswerDraft
import app.fortyseah.ui.JustSaved
import app.fortyseah.ui.model.StatusLine
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.RowsCard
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
import app.fortyseah.ui.res.save
import app.fortyseah.ui.res.shailah_next
import app.fortyseah.ui.res.shailah_previous
import app.fortyseah.ui.res.shailah_time_kind
import app.fortyseah.ui.res.shailah_title
import app.fortyseah.ui.res.shailos_none
import app.fortyseah.ui.res.shailos_title
import app.fortyseah.ui.settings.ArrowButton
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.kindName
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.PillShape
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.theme.swipeToMove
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
 * card and the open-shailos list's Niddah sheet. The engine runs only for Niddah, once per [key].
 */
@Composable
internal fun answerEffect(
    outcome: ShailahOutcome,
    at: Instant,
    tz: TimeZone,
    key: Any?,
    preview: () -> TodayView?,
): List<String> =
    when (outcome) {
        ShailahOutcome.PENDING -> {
            listOf(stringResource(Res.string.answer_effect_pending))
        }

        ShailahOutcome.CONTINUE -> {
            listOf(stringResource(Res.string.answer_effect_ok))
        }

        ShailahOutcome.NIDDAH -> {
            val view = remember(key) { preview() }
            // Other shailahs still open are not this answer's doing.
            listOf(stringResource(Res.string.answer_effect_niddah, timeText(at, tz))) +
                view
                    ?.lines
                    .orEmpty()
                    .filter { it != StatusLine.ShailahPending }
                    .map { statusText(it, tz) }
        }
    }

/** When a shailah was asked, in two lines: the date, then the time and what it is about. */
@Composable
private fun ShailahWhen(
    shailah: StoredEntry,
    align: Alignment.Horizontal,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val tz = shailah.place.timeZone
    val time = timeText(shailah.at, tz)
    Column(modifier, horizontalAlignment = align) {
        Text(shortDateText(shailah.at, tz), style = MaterialTheme.typography.bodyLarge)
        Text(
            shailah.shailahKind?.let { stringResource(Res.string.shailah_time_kind, time, kindName(it)) } ?: time,
            style = MaterialTheme.typography.bodySmall,
            color = color(p.textMuted),
        )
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
    SheetPage(
        title = stringResource(Res.string.shailah_title),
        onClose = actions::notYet,
        modifier = if (draft.fromList) modifier.swipeToMove(shailah.id, rtl, actions::move) else modifier,
        onTap = actions::pause,
        bodyTop = Space.Page,
        footer = {
            CountdownArea(
                autoSave = draft.autoSave,
                type = EntryType.SHAILAH,
                enabled = draft.complete,
                idleLabel = stringResource(Res.string.save),
                onClick = actions::submit,
            ) {
                TextButton(onClick = actions::notYet, modifier = Modifier.heightIn(min = Sizes.Touch)) {
                    Text(stringResource(Res.string.answer_not_yet), color = color(p.textMuted))
                }
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (draft.fromList) {
                ArrowButton("‹", stringResource(Res.string.shailah_previous), hasPrevious) { actions.move(-1) }
            }
            ShailahWhen(shailah, Alignment.CenterHorizontally, Modifier.weight(1f))
            if (draft.fromList) {
                ArrowButton("›", stringResource(Res.string.shailah_next), hasNext) { actions.move(1) }
            }
        }
        // An answer saved before can also go back to waiting for the rav.
        val choices =
            listOf(ShailahOutcome.CONTINUE, ShailahOutcome.NIDDAH) +
                listOfNotNull(ShailahOutcome.PENDING.takeIf { shailah.shailahOutcome != ShailahOutcome.PENDING })
        choices.forEach { outcome ->
            AnswerChoice(
                label =
                    if (outcome == ShailahOutcome.CONTINUE) {
                        stringResource(Res.string.answer_ok_continue)
                    } else {
                        answerName(outcome)
                    },
                lines = answerEffect(outcome, shailah.at, tz, shailah) { preview(outcome) },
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
        shape = RoundedCornerShape(Corner.Card),
        border = BorderStroke(Sizes.Outline, color(if (selected) p.shailah else p.border)),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Corner.Card))
                .clickable(role = Role.RadioButton, onClick = onClick)
                .semantics { this.selected = selected },
    ) {
        Column(Modifier.padding(Space.Large), verticalArrangement = Arrangement.spacedBy(Space.Tight)) {
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
            lines.forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, color = color(p.textMuted))
            }
        }
    }
}

/**
 * A small slate pill for a shailah: "2 Shailos" on Today and a picked kind on the entry screen ([filled]),
 * "Shailah · 9:05 AM · pending" on the day card and a kind not picked (outlined). With [selected], it is one of
 * a set of choices for screen readers.
 */
@Composable
fun ShailahPill(
    text: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
) {
    val p = LocalPalette.current
    Surface(
        color = color(if (filled) p.shailah else p.surface),
        contentColor = color(if (filled) p.onShailah else p.shailah),
        shape = PillShape,
        border = if (filled) null else BorderStroke(Sizes.Line, color(p.shailah)),
        modifier =
            modifier
                .heightIn(min = Sizes.Touch)
                .clip(PillShape)
                .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier),
        onClick = onClick,
    ) {
        Box(
            Modifier.heightIn(min = Sizes.Touch).padding(horizontal = Space.Medium),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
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
    Box(modifier.fillMaxSize()) {
        SheetPage(stringResource(Res.string.shailos_title), onClose, bodyTop = Space.Page, bodySpacing = Space.Small) {
            if (shailahs.isEmpty()) {
                Text(
                    stringResource(Res.string.shailos_none),
                    style = MaterialTheme.typography.bodyLarge,
                    color = color(p.textMuted),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = Space.EmptyList),
                )
            }
            if (shailahs.isNotEmpty()) {
                RowsCard {
                    shailahs.forEach { shailah ->
                        key(shailah.id) {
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
            UndoBar(justSaved, onUndo, Modifier.align(Alignment.BottomCenter).padding(Space.Page))
        }
    }
    confirming?.let { shailah ->
        ModalBottomSheet(onDismissRequest = { confirming = null }, containerColor = color(p.surface)) {
            Column(
                Modifier.fillMaxWidth().padding(start = Space.Section, end = Space.Section, bottom = Space.End),
                verticalArrangement = Arrangement.spacedBy(Space.Small),
            ) {
                Text(answerName(ShailahOutcome.NIDDAH), style = MaterialTheme.typography.titleSmall)
                answerEffect(ShailahOutcome.NIDDAH, shailah.at, shailah.place.timeZone, shailah) {
                    preview(shailah.id, ShailahOutcome.NIDDAH)
                }.forEach {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = color(p.textMuted))
                }
                Row(Modifier.fillMaxWidth().padding(top = Space.Small), horizontalArrangement = Arrangement.End) {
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
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // In screen pixels, right positive, as the drag reports it, whatever the reading direction.
    var drag by remember { mutableFloatStateOf(0f) }
    val ok = answerName(ShailahOutcome.CONTINUE)
    val niddah = answerName(ShailahOutcome.NIDDAH)
    // Toward the end of the line is OK (right in English, left in Hebrew and Yiddish).
    val towardEnd = if (rtl) drag < 0 else drag > 0
    Box(
        Modifier
            .fillMaxWidth()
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
            // The label sits where the row has moved away from: the start of the line for OK.
            Text(
                if (towardEnd) ok else niddah,
                color = color(if (towardEnd) p.onMikvah else p.onSighting),
                style = MaterialTheme.typography.labelLarge,
                modifier =
                    Modifier
                        .align(if (towardEnd) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = Space.Page),
            )
        }
        // The row on the card's own white, sliding over the color of the answer it would give.
        Surface(
            color = color(p.surface),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .absoluteOffset { IntOffset(drag.roundToInt(), 0) }
                    .pointerInput(shailah.id, rtl) {
                        val threshold = Sizes.SwipeToAnswer.toPx()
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
            val tz = shailah.place.timeZone
            val time = timeText(shailah.at, tz)
            RowFrame(
                Modifier,
                icon = null,
                title = shortDateText(shailah.at, tz),
                detail =
                    shailah.shailahKind?.let { stringResource(Res.string.shailah_time_kind, time, kindName(it)) }
                        ?: time,
            ) { LineIconView(LineIcon.FORWARD, color(p.textMuted)) }
        }
    }
}
