package app.fortyseah.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.parts.NoticeDialog
import app.fortyseah.design.parts.OutlineButton
import app.fortyseah.design.res.ok
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.Space
import app.fortyseah.engine.facts.MikvahNights
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_counts_from
import app.fortyseah.ui.res.entry_night_of
import app.fortyseah.ui.res.location_off_note
import app.fortyseah.ui.res.saved_edit
import app.fortyseah.ui.res.saved_periods
import app.fortyseah.ui.res.saved_title
import app.fortyseah.ui.res.somewhere_else_now
import app.fortyseah.ui.res.somewhere_else_then
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.kindName
import app.fortyseah.ui.text.nightText
import app.fortyseah.ui.text.typeName
import app.fortyseah.zmanim.ui.place.placeLabel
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
    mikvahNights: (Place, StoredEntry?) -> MikvahNights,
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
                entryLines(entry, entryDay, mikvahNights).forEach { Text(it) }
            } else {
                val periods = entries.count { it.type == EntryType.SIGHTING }
                Text(pluralStringResource(Res.plurals.saved_periods, periods, periods))
                Text(placeLabel(entries.first().place))
            }
            if (locationOff) Text(stringResource(Res.string.location_off_note))
            OutlineButton(
                stringResource(if (forNow) Res.string.somewhere_else_now else Res.string.somewhere_else_then),
                onElsewhere,
                Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * A saved [entry] in words, for a dialog about it: its type, its day or night, any time and answer, and its city, with
 * the nightfall a mikvah entered ahead counts from.
 */
@Composable
internal fun entryLines(
    entry: StoredEntry,
    entryDay: (EntryType, Instant, Place) -> LocalDate,
    mikvahNights: (Place, StoredEntry?) -> MikvahNights,
): List<String> {
    val type = entry.type
    val day = entryDay(type, entry.at, entry.place)
    val date = shortDateText(day)
    val nights = if (type == EntryType.MIKVAH) mikvahNights(entry.place, entry) else null
    val city = placeLabel(entry.place)
    val time = timeText(entry.at, entry.place.timeZone)
    return listOfNotNull(
        typeName(type),
        when {
            nights != null -> nightText(day, nights) ?: "${stringResource(Res.string.entry_night_of)} $date"
            type.hasTime && !type.isOfADay -> stringResource(DesignRes.string.two_parts, date, time)
            else -> date
        },
        entry.shailahKind?.let { kindName(it) },
        if (type == EntryType.SHAILAH && entry.shailahOutcome != ShailahOutcome.PENDING) {
            answerName(entry.shailahOutcome)
        } else {
            null
        },
        nights?.countsFrom(day)?.let {
            stringResource(Res.string.entry_counts_from, timeText(it, entry.place.timeZone), city)
        } ?: city,
    )
}
