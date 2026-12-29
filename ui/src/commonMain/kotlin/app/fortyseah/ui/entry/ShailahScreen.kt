package app.fortyseah.ui.entry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.SwipeAction
import app.fortyseah.design.parts.SwipeRow
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.color
import app.fortyseah.engine.facts.AnswerPreview
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.ui.model.status
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_confirm
import app.fortyseah.ui.res.answer_effect_niddah
import app.fortyseah.ui.res.answer_effect_niddah_already
import app.fortyseah.ui.res.answer_effect_ok
import app.fortyseah.ui.res.shailos_none
import app.fortyseah.ui.res.shailos_title
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.kindName
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.textInPlace
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * What an answer would change, in a line or two; nothing while it waits. The engine runs only for Niddah, once
 * per [key].
 */
@Composable
internal fun answerEffect(
    outcome: ShailahOutcome,
    at: Instant,
    /** Where the shailah was asked. */
    place: Place,
    /** Where [preview] works out its times. */
    previewedAt: Place,
    key: Any?,
    preview: () -> AnswerPreview?,
): List<String> =
    when (outcome) {
        ShailahOutcome.PENDING -> {
            emptyList()
        }

        ShailahOutcome.CONTINUE -> {
            listOf(stringResource(Res.string.answer_effect_ok))
        }

        ShailahOutcome.NIDDAH -> {
            val answered = remember(key) { preview() }
            val counts =
                if (answered?.isSighting == false) {
                    stringResource(Res.string.answer_effect_niddah_already)
                } else {
                    val sighting = stringResource(Res.string.answer_effect_niddah, timeText(at, place.timeZone))
                    textInPlace(sighting, place, current = previewedAt)
                }
            // Other shailahs still open are not this answer's doing.
            listOf(counts) +
                answered
                    ?.today
                    ?.lines
                    .orEmpty()
                    .filterNot { it is StatusLine.ShailahPending }
                    .map { statusText(it, previewedAt) }
        }
    }

/** A shailah's time, what it is about when picked, and its city: "9:05 AM · Bedikah · Brooklyn, NY". */
@Composable
private fun timeAndKind(shailah: StoredEntry): String {
    val time = timeText(shailah.at, shailah.place.timeZone)
    val parts = listOfNotNull(time, shailah.shailahKind?.let { kindName(it) })
    return textInPlace(dateLineText(parts), shailah.place)
}

/** Filled when it is the picked kind; with [selected] it is one of a set of choices for screen readers. */
@Composable
fun ShailahPill(
    text: String,
    onClick: () -> Unit,
    selected: Boolean? = null,
    icon: LineIcon? = null,
) {
    val p = LocalPalette.current
    Chip(
        text,
        onClick,
        selected = selected,
        filled = selected == true,
        icon = icon,
        tint = color(p.status.shailah),
        onTint = color(p.status.onShailah),
        ink = color(p.status.shailah),
        outline = color(p.status.shailah),
    )
}

/** Asks before a shailah is answered [outcome], with its date and what that changes; the call takes it. */
@Composable
internal fun askAnswer(
    outcome: ShailahOutcome,
    preview: (String, ShailahOutcome) -> AnswerPreview?,
    onAnswer: (String, ShailahOutcome) -> Unit,
    /** Where [preview] works out its times. */
    here: Place,
): (StoredEntry) -> Unit =
    askFirst(
        { answerName(outcome) },
        stringResource(Res.string.answer_confirm),
        { shailah ->
            listOf(shortDateText(shailah.at, shailah.place.timeZone)) +
                answerEffect(outcome, shailah.at, shailah.place, here, shailah) { preview(shailah.id, outcome) }
        },
    ) { onAnswer(it.id, outcome) }

/**
 * The open-shailos list (spec). Swiping toward the end answers OK at once; toward the start asks first, showing
 * what Niddah would change.
 */
@Composable
fun ShailahListScreen(
    shailahs: List<StoredEntry>,
    preview: (String, ShailahOutcome) -> AnswerPreview?,
    onOpen: (String) -> Unit,
    onAnswer: (String, ShailahOutcome) -> Unit,
    onBack: () -> Unit,
    /** Where [preview] works out its times. */
    here: Place,
) {
    val confirmNiddah = askAnswer(ShailahOutcome.NIDDAH, preview, onAnswer, here)
    CardPage(stringResource(Res.string.shailos_title), onBack) {
        if (shailahs.isEmpty()) {
            Note(stringResource(Res.string.shailos_none))
        } else {
            Section(null) {
                shailahs.forEach { shailah ->
                    key(shailah.id) {
                        ShailahRow(
                            shailah = shailah,
                            onOpen = { onOpen(shailah.id) },
                            onOk = { onAnswer(shailah.id, ShailahOutcome.CONTINUE) },
                            onNiddah = { confirmNiddah(shailah) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * One open shailah: its date, time, kind and city. Swiped toward the end of the line (right in English, left in Hebrew
 * and Yiddish) it answers OK; swiped toward the start it asks about Niddah.
 */
@Composable
private fun ShailahRow(
    shailah: StoredEntry,
    onOpen: () -> Unit,
    onOk: () -> Unit,
    onNiddah: () -> Unit,
) {
    val p = LocalPalette.current
    SwipeRow(
        SwipeAction(answerName(ShailahOutcome.CONTINUE), p.status.mikvah, p.status.onMikvah, onOk),
        SwipeAction(answerName(ShailahOutcome.NIDDAH), p.status.sighting, p.status.onSighting, onNiddah),
    ) { modifier ->
        ListRow(
            shortDateText(shailah.at, shailah.place.timeZone),
            detail = timeAndKind(shailah),
            onClick = onOpen,
            modifier = modifier,
        )
    }
}
