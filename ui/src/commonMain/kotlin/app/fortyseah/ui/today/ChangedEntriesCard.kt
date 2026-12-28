package app.fortyseah.ui.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.rememberPastDoubleTap
import app.fortyseah.design.text.shortDateText
import app.fortyseah.engine.rules.EntryDay
import app.fortyseah.ui.ChangedEntry
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.changed_body
import app.fortyseah.ui.res.changed_check
import app.fortyseah.ui.res.changed_fix
import app.fortyseah.ui.res.changed_leave
import app.fortyseah.ui.res.changed_list_title
import app.fortyseah.ui.res.changed_now
import app.fortyseah.ui.res.changed_now_not
import app.fortyseah.ui.res.changed_title
import app.fortyseah.ui.res.changed_was
import app.fortyseah.ui.res.changed_was_not
import app.fortyseah.ui.text.onahWhen
import app.fortyseah.ui.text.typeName
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The card at the top of Today while the [changed] entries wait after an update, and the list of them it opens. */
@Composable
fun ChangedEntriesCard(
    changed: List<ChangedEntry>,
    /** False while a page is over Today, such as an entry opened from the list ([app.fortyseah.ui.PagesModel]). */
    showsList: Boolean,
    onFix: (String) -> Unit,
    onLeave: (String) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    TopCard(pluralStringResource(Res.plurals.changed_title, changed.size, changed.size), changedText(changed)) {
        CardAnswer(pluralStringResource(Res.plurals.changed_check, changed.size), { open = true })
    }
    if (open && showsList) {
        BottomSheet({ open = false }, stringResource(Res.string.changed_list_title)) {
            ChangedEntryList(changed, onFix, onLeave)
        }
    }
}

@Composable
private fun changedText(changed: List<ChangedEntry>): String =
    pluralStringResource(Res.plurals.changed_body, changed.size)

/** What the list shows, apart from its sheet. */
@Composable
internal fun ChangedEntryList(
    changed: List<ChangedEntry>,
    onFix: (String) -> Unit,
    onLeave: (String) -> Unit,
) {
    // Begun anew as one goes, so a double tap on it does not leave the next, which takes its place.
    val pastDoubleTap = key(changed.size) { rememberPastDoubleTap() }
    Note(changedText(changed))
    changed.forEach { (entry, was, now) ->
        val days =
            listOf(
                dayText(was, Res.string.changed_was, Res.string.changed_was_not),
                dayText(now, Res.string.changed_now, Res.string.changed_now_not),
            )
        AnswerCard(typeName(entry.type), days.joinToString("\n")) {
            CardAnswer(stringResource(Res.string.changed_fix), { onFix(entry.id) })
            QuietButton(stringResource(Res.string.changed_leave), pastDoubleTap { onLeave(entry.id) })
        }
    }
}

/** [day] in the words of [counts], with its onah if it has one, or [countsNot] for null. */
@Composable
private fun dayText(
    day: EntryDay?,
    counts: StringResource,
    countsNot: StringResource,
): String {
    if (day == null) return stringResource(countsNot)
    val date = shortDateText(day.date)
    return stringResource(counts, day.onah?.let { onahWhen(date, it) } ?: date)
}
