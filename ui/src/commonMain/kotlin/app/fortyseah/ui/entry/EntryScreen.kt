package app.fortyseah.ui.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.EntryDraft
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.Palette
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.cancel
import app.fortyseah.ui.res.clock_24h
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
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_needs_place
import app.fortyseah.ui.res.hint_needs_time
import app.fortyseah.ui.res.hint_paused
import app.fortyseah.ui.res.ok
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.submit_seconds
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
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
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
    var pickingDate by remember { mutableStateOf(false) }
    var pickingClock by remember { mutableStateOf(false) }
    var pickingPlace by remember { mutableStateOf(false) }
    var pickingAnswer by remember { mutableStateOf(false) }
    var writingNote by remember { mutableStateOf(false) }

    CountdownTicker(draft.autoSave.running && draft.complete, actions::tick)

    val title = if (draft.editing != null) Res.string.entry_edit_title else Res.string.entry_title
    SheetPage(
        title = stringResource(title),
        onClose = actions::cancel,
        modifier = modifier,
        onTap = actions::pause,
        bodySpacing = 28.dp,
        footer = { SubmitArea(draft, actions) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.entry_type),
                style = MaterialTheme.typography.labelMedium,
                color = color(p.textMuted),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                draft.mainTypes.forEach { type ->
                    TypeChip(typeName(type), type, type == draft.type) { actions.pickType(type) }
                }
                if (draft.showMore) {
                    EntryChoices.more.forEach { type ->
                        TypeChip(typeName(type), type, type == draft.type) { actions.pickType(type) }
                    }
                } else {
                    TypeChip(stringResource(Res.string.type_more), null, false) { actions.showMore() }
                }
            }
            // What a shailah is about: a second, smaller row inside the Type block, which grows by it.
            if (draft.type == EntryType.SHAILAH) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShailahKind.entries.forEach { kind ->
                        ShailahPill(
                            kindName(kind),
                            filled = kind == draft.kind,
                            onClick = { actions.pickKind(kind) },
                            selected =
                                kind == draft.kind,
                        )
                    }
                }
            }
        }

        val tz = (draft.place ?: currentPlace)?.timeZone ?: TimeZone.currentSystemDefault()
        Surface(color = color(p.surface), shape = RoundedCornerShape(16.dp)) {
            Column {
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
                FormRow(
                    stringResource(if (mikvah) Res.string.entry_night_of else Res.string.entry_day),
                    dayValue,
                ) {
                    actions.pause()
                    pickingDate = true
                }
                if (!mikvah) {
                    HorizontalDivider(Modifier.padding(start = 18.dp), color = color(p.surfaceMuted))
                    val timeValue =
                        if (draft.timeChosen) {
                            timeText(
                                draft.at,
                                tz,
                            )
                        } else {
                            stringResource(Res.string.entry_choose_time)
                        }
                    FormRow(stringResource(Res.string.entry_time), timeValue) {
                        actions.pause()
                        pickingClock = true
                    }
                }
                HorizontalDivider(Modifier.padding(start = 18.dp), color = color(p.surfaceMuted))
                FormRow(stringResource(Res.string.entry_location), placeLabel(draft.place, currentPlace)) {
                    actions.pause()
                    pickingPlace = true
                }
                if (draft.type == EntryType.SHAILAH) {
                    HorizontalDivider(Modifier.padding(start = 18.dp), color = color(p.surfaceMuted))
                    FormRow(stringResource(Res.string.entry_answer), answerName(draft.outcome)) {
                        actions.pause()
                        pickingAnswer = true
                    }
                }
                HorizontalDivider(Modifier.padding(start = 18.dp), color = color(p.surfaceMuted))
                FormRow(
                    stringResource(Res.string.entry_note),
                    draft.note.trim().ifEmpty { stringResource(Res.string.entry_note_add) },
                ) {
                    actions.pause()
                    writingNote = true
                }
            }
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
    if (pickingDate) {
        DateDialog(draft.at.toLocalDateTime(dialogZone).date) {
            pickingDate = false
            if (it != null) actions.pickDate(it)
        }
    }
    if (pickingClock) {
        TimeDialog(draft.at.toLocalDateTime(dialogZone).time) {
            pickingClock = false
            if (it != null) actions.pickClock(it)
        }
    }
    if (pickingAnswer) {
        ChoiceDialog(
            title = stringResource(Res.string.entry_answer),
            choices = ShailahOutcome.entries.map { it to answerName(it) },
            selected = draft.outcome,
        ) {
            pickingAnswer = false
            if (it != null) actions.pickAnswer(it)
        }
    }
    if (writingNote) {
        TextDialog(stringResource(Res.string.entry_note), draft.note) {
            writingNote = false
            if (it != null) actions.setNote(it)
        }
    }
    if (pickingPlace) {
        ChoiceDialog(
            title = stringResource(Res.string.entry_location),
            choices =
                (listOfNotNull(currentPlace) + recentPlaces.filter { it != currentPlace })
                    .map { it to placeLabel(it, currentPlace) },
            selected = draft.place,
        ) {
            pickingPlace = false
            if (it != null) actions.pickPlace(it)
        }
    }
}

@Composable
private fun TypeChip(
    label: String,
    /** Null for More…, in the quiet gray. */
    type: EntryType?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val tint = type?.let { p.fill(it) } ?: p.textMuted
    val fill = if (selected) color(tint) else color(p.surface)
    // Text on a selected chip is the fill's own, so dark brown on amber, which white would not pass.
    val ink = if (selected && type != null) color(p.onFill(type)) else color(p.text)
    Surface(
        color = fill,
        contentColor = ink,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, if (selected) color(tint) else color(p.border)),
        modifier =
            Modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(role = Role.RadioButton, onClick = onClick)
                .semantics { this.selected = selected },
    ) {
        Row(
            Modifier.heightIn(min = 44.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (selected) ink else color(tint)))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun FormRow(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = color(p.textMuted),
            modifier = Modifier.weight(1f),
        )
        Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
    }
}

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
            TextButton(onClick = actions::delete, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.entry_delete), color = color(p.textMuted))
            }
        }
    }
}

/** The helper line under the card has room for three lines. */
private const val MAX_EFFECT_LINES = 3
