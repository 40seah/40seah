package app.fortyseah.ui.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.text.shortDateText
import app.fortyseah.engine.facts.EntryDay
import app.fortyseah.ui.ChangedEntry
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.changed_body
import app.fortyseah.ui.res.changed_check
import app.fortyseah.ui.res.changed_fix
import app.fortyseah.ui.res.changed_leave
import app.fortyseah.ui.res.changed_list_note
import app.fortyseah.ui.res.changed_list_title
import app.fortyseah.ui.res.changed_now
import app.fortyseah.ui.res.changed_now_not
import app.fortyseah.ui.res.changed_title
import app.fortyseah.ui.res.changed_was
import app.fortyseah.ui.res.changed_was_not
import app.fortyseah.ui.res.onah_when_day
import app.fortyseah.ui.res.onah_when_night
import app.fortyseah.ui.text.typeName
import app.fortyseah.zmanim.Onah
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The card at the top of Today while the [changed] entries wait after an update, and the list of them it opens. */
@Composable
fun ChangedEntriesCard(
    changed: List<ChangedEntry>,
    /** No page is over Today: the list is a window over the whole app, so it waits until an entry opened from it closes. */
    onTop: Boolean,
    onFix: (String) -> Unit,
    onLeave: (String) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    TopCard(
        pluralStringResource(Res.plurals.changed_title, changed.size, changed.size),
        pluralStringResource(Res.plurals.changed_body, changed.size),
    ) {
        TopCardAnswer(pluralStringResource(Res.plurals.changed_check, changed.size), { open = true })
    }
    if (open && onTop) {
        BottomSheet({ open = false }, stringResource(Res.string.changed_list_title)) {
            ChangedEntryList(changed, onFix, onLeave)
        }
    }
}

/** What the list shows, apart from its sheet. */
@Composable
internal fun ChangedEntryList(
    changed: List<ChangedEntry>,
    onFix: (String) -> Unit,
    onLeave: (String) -> Unit,
) {
    Note(pluralStringResource(Res.plurals.changed_list_note, changed.size))
    changed.forEach { (entry, was, now) ->
        AnswerCard(typeName(entry.type), "${wasText(was)}\n${nowText(now)}") {
            TopCardAnswer(stringResource(Res.string.changed_fix), { onFix(entry.id) })
            QuietButton(stringResource(Res.string.changed_leave), { onLeave(entry.id) })
        }
    }
}

@Composable
private fun wasText(day: EntryDay?): String =
    day?.let { stringResource(Res.string.changed_was, dayText(it)) } ?: stringResource(Res.string.changed_was_not)

@Composable
private fun nowText(day: EntryDay?): String =
    day?.let { stringResource(Res.string.changed_now, dayText(it)) } ?: stringResource(Res.string.changed_now_not)

/** "Thu, Dec 3", with "night" or "daytime" for an entry that counts from its onah. */
@Composable
private fun dayText(day: EntryDay): String {
    val date = shortDateText(day.date)
    return when (day.onah) {
        Onah.NIGHT -> stringResource(Res.string.onah_when_night, date)
        Onah.DAY -> stringResource(Res.string.onah_when_day, date)
        null -> date
    }
}
