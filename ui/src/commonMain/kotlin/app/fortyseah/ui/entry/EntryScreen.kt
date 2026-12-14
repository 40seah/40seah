package app.fortyseah.ui.entry

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.EntryDraft
import app.fortyseah.ui.model.DAY_SLOTS
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.parts.Chip
import app.fortyseah.ui.parts.ChipsBlock
import app.fortyseah.ui.parts.Hint
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.place.placeName
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.cancel
import app.fortyseah.ui.res.entry_answer
import app.fortyseah.ui.res.entry_choose_place
import app.fortyseah.ui.res.entry_choose_time
import app.fortyseah.ui.res.entry_counts_explain
import app.fortyseah.ui.res.entry_counts_for_kavua
import app.fortyseah.ui.res.entry_counts_for_vestos
import app.fortyseah.ui.res.entry_day
import app.fortyseah.ui.res.entry_delete
import app.fortyseah.ui.res.entry_edit_title
import app.fortyseah.ui.res.entry_location
import app.fortyseah.ui.res.entry_mikvah_shailah_open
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
import app.fortyseah.ui.res.entry_which_bedikah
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
import app.fortyseah.ui.text.slotName
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** What the entry screen can do; the model behind it makes every change. */
interface EntryActions {
    fun cancel() {}

    fun pickType(type: EntryType) {}

    fun showMore() {}

    /** A new day for the entry; its time of day stays (a hefsek or mikvah takes that day's usual time). */
    fun pickDate(date: LocalDate) {}

    /** A new time of day for the entry; its day stays. */
    fun pickClock(time: LocalTime) {}

    fun pickPlace(to: Place) {}

    /** Deletes the saved entry being changed. */
    fun deleteEditing() {}

    /** For a saved sighting: whether it counts for vestos and toward a veses kavua. Saved with the entry. */
    fun setCounts(
        forVestos: Boolean,
        forKavua: Boolean,
    ) {}

    /** For a shailah: what it is about. */
    fun pickKind(kind: ShailahKind) {}

    /** For a bedikah, or a shailah about one: which one it is. */
    fun pickSlot(slot: BedikahSlot) {}

    /** For a shailah: its answer, when it is already known. "Ask rav" saves it pending. */
    fun pickOutcome(outcome: ShailahOutcome) {}

    fun setNote(note: String) {}
}

/**
 * The entry screen (spec, "Entry screen"): type, day, time and place are filled in from the button press. Submit
 * counts down and saves at zero; a tap anywhere else pauses it, after which only Submit saves.
 */
@Composable
fun EntryScreen(
    draft: EntryDraft,
    now: Instant,
    currentPlace: Place?,
    recentPlaces: List<Place>,
    sunset: (LocalDate, Place) -> Instant,
    /** The day an entry of a type at a moment is of, at a place: a mikvah entered the morning after is last night's. */
    entryDay: (EntryType, Instant, Place?) -> LocalDate,
    actions: EntryActions,
    countdown: CountdownActions,
    modifier: Modifier = Modifier,
    preview: (EntryDraft) -> TodayView? = { null },
    shailahOpen: Boolean = false,
) {
    val p = LocalPalette.current
    val tz = draft.zone(currentPlace) ?: TimeZone.currentSystemDefault()
    // The countdown redraws this screen ten times a second; the day changes only with the entry.
    val day = remember(draft.type, draft.at, draft.place) { entryDay(draft.type, draft.at, draft.place) }
    // The one picker open over the screen; opening one pauses the countdown.
    var picking by remember { mutableStateOf<Picker?>(null) }
    val open = { picker: Picker ->
        countdown.pause()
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

    val title = if (draft.editing != null) Res.string.entry_edit_title else Res.string.entry_title
    SheetPage(
        title = stringResource(title),
        onClose = actions::cancel,
        modifier = modifier,
        onTap = countdown::pause,
        bodySpacing = Space.Section,
        footer = { SubmitArea(draft, actions, countdown) },
    ) {
        Column {
            ChipsBlock(stringResource(Res.string.entry_type)) {
                val types = if (draft.showMore) draft.mainTypes + EntryChoices.more else draft.mainTypes
                types.forEach { type -> TypeChip(type, type == draft.type) { actions.pickType(type) } }
                if (!draft.showMore) {
                    // More… opens more types rather than being one of them: a quiet gray button.
                    Chip(stringResource(Res.string.type_more), actions::showMore, tint = color(p.textMuted), dot = true)
                }
            }
            // What a shailah is about: a second, smaller row inside the Type block, which grows by it.
            if (draft.type == EntryType.SHAILAH) {
                ChipsBlock(null) {
                    ShailahKind.entries.forEach { kind ->
                        ShailahPill(
                            kindName(kind),
                            onClick = { actions.pickKind(kind) },
                            selected = kind == draft.kind,
                        )
                    }
                }
            }
            // Which bedikah: so a check-off filled in later, or a shailah about one, lands in its place.
            if (draft.aboutBedikah) {
                ChipsBlock(stringResource(Res.string.entry_which_bedikah)) {
                    (DAY_SLOTS + BedikahSlot.AfterOnah).forEach { slot ->
                        Chip(slotName(slot), { actions.pickSlot(slot) }, selected = slot == draft.slot)
                    }
                }
            }
        }

        RowsCard {
            // The day and the time of day are chosen apart, so an entry from a calendar day opens
            // on that day and a time is one tap. A hefsek or mikvah has no time row: it is of the day, or night.
            val mikvah = draft.type == EntryType.MIKVAH
            val dayValue =
                if (day == now.toLocalDateTime(tz).date) {
                    stringResource(Res.string.entry_today)
                } else {
                    shortDateText(day)
                }
            ListRow(
                stringResource(if (mikvah) Res.string.entry_night_of else Res.string.entry_day),
                value = dayValue,
                onClick = { open(Picker.DATE) },
            )
            if (!draft.dayOnly) {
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

        // Sunset changes only with the day or place.
        val sunsetAt = draft.place?.let { place -> remember(day, place) { sunset(day, place) } }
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
                if (draft.type == EntryType.MIKVAH && shailahOpen) {
                    add(stringResource(Res.string.entry_mikvah_shailah_open))
                }
                addAll(effect)
                if (effect.isEmpty() &&
                    draft.timeChosen &&
                    draft.autoSave.total != null &&
                    !draft.dayOnly
                ) {
                    add(stringResource(Res.string.entry_time_note))
                }
                val place = draft.place
                if (effect.isEmpty() && place != null && sunsetAt != null) {
                    add(stringResource(Res.string.entry_sunset_today, timeText(sunsetAt, place.timeZone)))
                }
            }.joinToString("\n")
        Hint(helper, Modifier.fillMaxWidth(), TextAlign.Center)
        if (draft.editing != null && draft.type == EntryType.SIGHTING) {
            RowsCard {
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
            }
            Note(stringResource(Res.string.entry_counts_explain))
        }
    }

    when (picking) {
        Picker.DATE -> {
            // No day later than the one an entry made now is of: none still ahead.
            DateDialog(day, latest = entryDay(draft.type, now, draft.place)) {
                done(it, actions::pickDate)
            }
        }

        Picker.CLOCK -> {
            TimeDialog(draft.at.toLocalDateTime(tz).time) { done(it, actions::pickClock) }
        }

        Picker.ANSWER -> {
            ChoiceDialog(
                title = stringResource(Res.string.entry_answer),
                choices = ShailahOutcome.entries.map { it to answerName(it) },
                selected = draft.outcome,
            ) { done(it, actions::pickOutcome) }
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
        place == null -> {
            stringResource(Res.string.entry_choose_place)
        }

        place.label == null && place != current -> {
            "${(place.latitude * 100).toInt() / 100.0}, ${(place.longitude * 100).toInt() / 100.0}"
        }

        else -> {
            placeName(place)
        }
    }

/** The hint over Submit and Submit itself, whose fill shows the countdown; Delete under it when editing. */
@Composable
private fun SubmitArea(
    draft: EntryDraft,
    actions: EntryActions,
    countdown: CountdownActions,
) {
    CountdownArea(
        autoSave = draft.autoSave,
        type = draft.type,
        enabled = draft.complete,
        idleLabel = stringResource(if (draft.editing != null) Res.string.entry_save else Res.string.submit),
        actions = countdown,
        hint =
            when {
                draft.place == null -> stringResource(Res.string.hint_needs_place)
                !draft.timeChosen -> stringResource(Res.string.hint_needs_time)
                draft.editing != null -> null
                else -> countdownHint(draft.autoSave)
            },
        // Delete is quiet and comes with Undo, so no confirmation is asked.
        secondary = stringResource(Res.string.entry_delete).takeIf { draft.editing != null },
        onSecondary = actions::deleteEditing,
    )
}

/** The helper line under the card has room for three lines. */
private const val MAX_EFFECT_LINES = 3
