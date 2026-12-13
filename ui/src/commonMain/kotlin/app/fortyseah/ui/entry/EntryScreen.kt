package app.fortyseah.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.EntryDraft
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.parts.Chip
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.cancel
import app.fortyseah.ui.res.entry_answer
import app.fortyseah.ui.res.entry_choose_place
import app.fortyseah.ui.res.entry_choose_time
import app.fortyseah.ui.res.entry_counts_explain
import app.fortyseah.ui.res.entry_counts_for_kavua
import app.fortyseah.ui.res.entry_counts_for_vestos
import app.fortyseah.ui.res.entry_current_location
import app.fortyseah.ui.res.entry_day
import app.fortyseah.ui.res.entry_delete
import app.fortyseah.ui.res.entry_edit_title
import app.fortyseah.ui.res.entry_location
import app.fortyseah.ui.res.entry_night_of
import app.fortyseah.ui.res.entry_note
import app.fortyseah.ui.res.entry_note_add
import app.fortyseah.ui.res.entry_save
import app.fortyseah.ui.res.entry_sunset_today
import app.fortyseah.ui.res.entry_time
import app.fortyseah.ui.res.entry_time_note
import app.fortyseah.ui.res.entry_title
import app.fortyseah.ui.res.entry_today
import app.fortyseah.ui.res.entry_type
import app.fortyseah.ui.res.hint_needs_place
import app.fortyseah.ui.res.hint_needs_time
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.type_more
import app.fortyseah.ui.settings.ChoiceDialog
import app.fortyseah.ui.settings.DateDialog
import app.fortyseah.ui.settings.TextDialog
import app.fortyseah.ui.settings.TimeDialog
import app.fortyseah.ui.settings.ToggleRow
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.kindName
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant

/** What the entry screen can do; the model behind it makes every change. */
interface EntryActions {
    fun pause()

    fun tick(step: Duration)

    fun submit()

    fun cancel()

    fun pickType(type: EntryType)

    fun showMore()

    /** A new day for the entry; its time of day stays (a mikvah takes that night's time). */
    fun pickDate(date: LocalDate)

    /** A new time of day for the entry; its day stays. */
    fun pickClock(time: LocalTime)

    fun pickPlace(place: Place)

    /** Deletes the saved entry being changed. */
    fun delete()

    /** For a saved sighting: whether it counts for vestos and toward a veses kavua. Saved with the entry. */
    fun setCounts(
        forVestos: Boolean,
        forKavua: Boolean,
    ) {}

    /** For a shailah: what it is about. */
    fun pickKind(kind: ShailahKind) {}

    /** For a shailah: its answer, when it is already known. "Ask rav" saves it pending. */
    fun pickAnswer(outcome: ShailahOutcome) {}

    fun setNote(note: String) {}
}

/**
 * The entry screen (spec, "Entry screen"): type, time and place are filled in from the button press. Submit
 * counts down and saves at zero; a tap anywhere else pauses it, after which only Submit saves.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryScreen(
    draft: EntryDraft,
    now: Instant,
    currentPlace: Place?,
    recentPlaces: List<Place>,
    sunset: (LocalDate, Place) -> Instant,
    actions: EntryActions,
    modifier: Modifier = Modifier,
    preview: (EntryDraft) -> TodayView? = { null },
) {
    val p = LocalPalette.current
    // The one picker open over the screen; opening one pauses the countdown.
    var picking by remember { mutableStateOf<Picker?>(null) }
    val open = { picker: Picker ->
        actions.pause()
        picking = picker
    }

    /** Closes the picker and uses what it gave, unless it was cancelled. */
    fun <T> done(
        value: T?,
        use: (T) -> Unit,
    ) {
        picking = null
        if (value != null) use(value)
    }

    CountdownTicker(draft.autoSave.running && draft.complete, actions::tick)

    val title = if (draft.editing != null) Res.string.entry_edit_title else Res.string.entry_title
    SheetPage(
        title = stringResource(title),
        onClose = actions::cancel,
        modifier = modifier,
        onTap = actions::pause,
        bodySpacing = Space.Section,
        footer = { SubmitArea(draft, actions) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.Small)) {
            Text(
                stringResource(Res.string.entry_type),
                style = MaterialTheme.typography.labelMedium,
                color = color(p.textMuted),
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(
                Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(Space.Small),
                verticalArrangement = Arrangement.spacedBy(Space.Small),
            ) {
                val types = if (draft.showMore) draft.mainTypes + EntryChoices.more else draft.mainTypes
                types.forEach { type -> TypeChip(type, type == draft.type) { actions.pickType(type) } }
                if (!draft.showMore) {
                    // More… opens more types rather than being one of them: a quiet gray button.
                    Chip(stringResource(Res.string.type_more), actions::showMore, tint = color(p.textMuted), dot = true)
                }
            }
            // What a shailah is about: a second, smaller row inside the Type block, which grows by it.
            if (draft.type == EntryType.SHAILAH) {
                FlowRow(
                    Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(Space.Small),
                    verticalArrangement = Arrangement.spacedBy(Space.Small),
                ) {
                    ShailahKind.entries.forEach { kind ->
                        ShailahPill(
                            kindName(kind),
                            onClick = { actions.pickKind(kind) },
                            selected = kind == draft.kind,
                        )
                    }
                }
            }
        }

        val tz = (draft.place ?: currentPlace)?.timeZone ?: TimeZone.currentSystemDefault()
        RowsCard {
            // The day and the time of day are chosen apart, so an entry from a calendar day opens
            // on that day and a time is one tap. A mikvah has no time row: it is that night's mikvah.
            val mikvah = draft.type == EntryType.MIKVAH
            val date = draft.at.toLocalDateTime(tz).date
            val dayValue =
                if (date == now.toLocalDateTime(tz).date) {
                    stringResource(Res.string.entry_today)
                } else {
                    shortDateText(date)
                }
            ListRow(
                stringResource(if (mikvah) Res.string.entry_night_of else Res.string.entry_day),
                value = dayValue,
                onClick = { open(Picker.DATE) },
            )
            if (!mikvah) {
                ListRow(
                    stringResource(Res.string.entry_time),
                    value =
                        if (draft.timeChosen) timeText(draft.at, tz) else stringResource(Res.string.entry_choose_time),
                    onClick = { open(Picker.CLOCK) },
                )
            }
            ListRow(
                stringResource(Res.string.entry_location),
                value = placeLabel(draft.place, currentPlace),
                onClick = { open(Picker.PLACE) },
            )
            if (draft.type == EntryType.SHAILAH) {
                ListRow(
                    stringResource(Res.string.entry_answer),
                    value = answerName(draft.outcome),
                    onClick = { open(Picker.ANSWER) },
                )
            }
            ListRow(
                stringResource(Res.string.entry_note),
                value = draft.note.trim().ifEmpty { stringResource(Res.string.entry_note_add) },
                onClick = { open(Picker.NOTE) },
            )
        }

        // The countdown redraws this screen ten times a second; sunset changes only with the day or place.
        val sunsetAt =
            draft.place?.let { place ->
                val date = draft.at.toLocalDateTime(place.timeZone).date
                remember(date, place) { sunset(date, place) }
            }
        // A shailah saved with its answer: what that answer changes, from the engine.
        val effect =
            if (draft.type == EntryType.SHAILAH && draft.outcome != ShailahOutcome.PENDING) {
                answerEffect(draft.outcome, draft.at, tz, draft.at to draft.place) { preview(draft) }
                    .take(MAX_EFFECT_LINES)
            } else {
                emptyList()
            }
        val helper =
            buildList {
                addAll(effect)
                if (effect.isEmpty() &&
                    draft.timeChosen &&
                    draft.autoSave.total != null
                ) {
                    add(stringResource(Res.string.entry_time_note))
                }
                val place = draft.place
                if (effect.isEmpty() && place != null && sunsetAt != null) {
                    add(stringResource(Res.string.entry_sunset_today, timeText(sunsetAt, place.timeZone)))
                }
            }.joinToString("\n")
        Text(
            helper,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
            color = color(p.textMuted),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (draft.editing != null && draft.type == EntryType.SIGHTING) {
            Column {
                ToggleRow(
                    stringResource(Res.string.entry_counts_for_vestos),
                    draft.countsForVestos,
                    { actions.setCounts(it, it) },
                )
                ToggleRow(
                    stringResource(Res.string.entry_counts_for_kavua),
                    draft.countsForKavua,
                    { actions.setCounts(draft.countsForVestos, it) },
                    enabled = draft.countsForVestos,
                )
                Text(
                    stringResource(Res.string.entry_counts_explain),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                    color = color(p.textMuted),
                )
            }
        }
    }

    val dialogZone = (draft.place ?: currentPlace)?.timeZone ?: TimeZone.currentSystemDefault()
    when (picking) {
        Picker.DATE -> {
            DateDialog(draft.at.toLocalDateTime(dialogZone).date) { done(it, actions::pickDate) }
        }

        Picker.CLOCK -> {
            TimeDialog(draft.at.toLocalDateTime(dialogZone).time) { done(it, actions::pickClock) }
        }

        Picker.ANSWER -> {
            ChoiceDialog(
                title = stringResource(Res.string.entry_answer),
                choices = ShailahOutcome.entries.map { it to answerName(it) },
                selected = draft.outcome,
            ) { done(it, actions::pickAnswer) }
        }

        Picker.NOTE -> {
            TextDialog(stringResource(Res.string.entry_note), draft.note) { done(it, actions::setNote) }
        }

        Picker.PLACE -> {
            ChoiceDialog(
                title = stringResource(Res.string.entry_location),
                choices =
                    (listOfNotNull(currentPlace) + recentPlaces.filter { it != currentPlace })
                        .map { it to placeLabel(it, currentPlace) },
                selected = draft.place,
            ) { done(it, actions::pickPlace) }
        }

        null -> {}
    }
}

/** An entry type's chip, in its color, with a dot. */
@Composable
private fun TypeChip(
    type: EntryType,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Chip(
        typeName(type),
        onClick,
        selected = selected,
        tint = color(p.fill(type)),
        // Text on a selected chip is the fill's own, so dark brown on amber, which white would not pass.
        onTint = color(p.onFill(type)),
        dot = true,
    )
}

/** The pickers the entry's rows open. */
private enum class Picker { DATE, CLOCK, PLACE, ANSWER, NOTE }

@Composable
private fun placeLabel(
    place: Place?,
    current: Place?,
): String =
    when {
        place == null -> stringResource(Res.string.entry_choose_place)
        place.label != null -> place.label!!
        place == current -> stringResource(Res.string.entry_current_location)
        else -> "${(place.latitude * 100).toInt() / 100.0}, ${(place.longitude * 100).toInt() / 100.0}"
    }

/** The hint over Submit and Submit itself, whose fill shows the countdown; Delete under it when editing. */
@Composable
private fun SubmitArea(
    draft: EntryDraft,
    actions: EntryActions,
) {
    val p = LocalPalette.current
    CountdownArea(
        autoSave = draft.autoSave,
        type = draft.type,
        enabled = draft.complete,
        idleLabel = stringResource(if (draft.editing != null) Res.string.entry_save else Res.string.submit),
        onClick = actions::submit,
        hint =
            when {
                draft.place == null -> stringResource(Res.string.hint_needs_place)
                !draft.timeChosen -> stringResource(Res.string.hint_needs_time)
                draft.editing != null -> null
                else -> countdownHint(draft.autoSave)
            },
    ) {
        if (draft.editing != null) {
            // Delete is quiet and comes with Undo, so no confirmation is asked.
            TextButton(onClick = actions::delete, modifier = Modifier.heightIn(min = Sizes.Touch)) {
                Text(stringResource(Res.string.entry_delete), color = color(p.textMuted))
            }
        }
    }
}

/** The helper line under the card has room for three lines. */
private const val MAX_EFFECT_LINES = 3
