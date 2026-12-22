package app.fortyseah.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.res.ok
import app.fortyseah.design.res.two_parts
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.parts.NoticeDialog
import app.fortyseah.ui.parts.OutlineButton
import app.fortyseah.ui.place.placeLabel
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_night_of
import app.fortyseah.ui.res.location_off_note
import app.fortyseah.ui.res.saved_edit
import app.fortyseah.ui.res.saved_periods
import app.fortyseah.ui.res.saved_title
import app.fortyseah.ui.res.somewhere_else_now
import app.fortyseah.ui.res.somewhere_else_then
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.Space
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/**
 * The window that confirms what was just saved: an entry with Edit, or past periods saved together ([entries]), and
 * the city, which [onElsewhere] corrects. With [locationOff] it says so, as the city may then be an old one.
 */
@Composable
fun SavedDialog(
    entries: List<StoredEntry>,
    /** The day an entry of a type at a moment is of, at a place, as the engine counts it. */
    entryDay: (EntryType, Instant, Place) -> LocalDate,
    /** The entry is of today, so the city is where she is, not where she was. */
    forNow: Boolean,
    locationOff: Boolean,
    onConfirm: () -> Unit,
    onElsewhere: () -> Unit,
    onEdit: () -> Unit,
) {
    val entry = entries.singleOrNull()
    NoticeDialog(
        title = stringResource(Res.string.saved_title),
        confirm = stringResource(DesignRes.string.ok),
        onConfirm = onConfirm,
        other = entry?.let { stringResource(Res.string.saved_edit) },
        onOther = onEdit,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.Small)) {
            if (entry != null) {
                val timed = entry.type.hasTime && !entry.type.isOfADay
                val time = if (timed) timeText(entry.at, entry.place.timeZone) else null
                entryLines(entry.type, entryDay(entry.type, entry.at, entry.place), time).forEach { Text(it) }
                if (entry.type == EntryType.SHAILAH && entry.shailahOutcome != ShailahOutcome.PENDING) {
                    Text(answerName(entry.shailahOutcome))
                }
            } else {
                val periods = entries.count { it.type == EntryType.SIGHTING }
                Text(pluralStringResource(Res.plurals.saved_periods, periods, periods))
            }
            Text(placeLabel(entries.first().place))
            if (locationOff) Text(stringResource(Res.string.location_off_note))
            OutlineButton(
                stringResource(if (forNow) Res.string.somewhere_else_now else Res.string.somewhere_else_then),
                onElsewhere,
                Modifier.fillMaxWidth(),
            )
        }
    }
}

/** An entry in words, for a dialog about it: its type, then its [day], a mikvah's under "Night of", with any [time]. */
@Composable
internal fun entryLines(
    type: EntryType,
    day: LocalDate,
    time: String? = null,
): List<String> {
    val date = shortDateText(day)
    return listOfNotNull(
        typeName(type),
        if (type == EntryType.MIKVAH) stringResource(Res.string.entry_night_of) else null,
        time?.let { stringResource(DesignRes.string.two_parts, date, it) } ?: date,
    )
}
