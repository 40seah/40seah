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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.EntryDraft
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.Palette
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.cancel
import app.fortyseah.ui.res.clock_24h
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
import app.fortyseah.ui.settings.ToggleRow
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.time.TimeSource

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
) {
    val p = LocalPalette.current
    var pickingDate by remember { mutableStateOf(false) }
    var pickingClock by remember { mutableStateOf(false) }
    var pickingPlace by remember { mutableStateOf(false) }

    val running = draft.autoSave.running && draft.complete
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = TimeSource.Monotonic.markNow()
        while (isActive) {
            delay(TICK_MS)
            val mark = TimeSource.Monotonic.markNow()
            actions.tick(mark - last)
            last = mark
        }
    }

    val quiet = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxSize()
            .background(color(p.background))
            .clickable(interactionSource = quiet, indication = null) { actions.pause() },
    ) {
        // Clear of the status bar, the camera cutout and the navigation bar.
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
        ) {
            Header(editing = draft.editing != null, onCancel = actions::cancel)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 28.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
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
                        EntryChoices.main.forEach { type ->
                            TypeChip(typeName(type), typeColor(type, p), type == draft.type) { actions.pickType(type) }
                        }
                        if (draft.showMore) {
                            EntryChoices.more.forEach { type ->
                                TypeChip(
                                    typeName(type),
                                    typeColor(type, p),
                                    type == draft.type,
                                ) { actions.pickType(type) }
                            }
                        } else {
                            TypeChip(stringResource(Res.string.type_more), p.textMuted, false) { actions.showMore() }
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
                    }
                }

                val helper =
                    buildList {
                        if (draft.timeChosen &&
                            draft.autoSave.total != null
                        ) {
                            add(stringResource(Res.string.entry_time_note))
                        }
                        draft.place?.let { place ->
                            val date = draft.at.toLocalDateTime(place.timeZone).date
                            add(
                                stringResource(
                                    Res.string.entry_sunset_today,
                                    timeText(sunset(date, place), place.timeZone),
                                ),
                            )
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
            SubmitArea(draft, actions)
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
        ClockDialog(draft.at.toLocalDateTime(dialogZone).time) {
            pickingClock = false
            if (it != null) actions.pickClock(it)
        }
    }
    if (pickingPlace) {
        PlaceDialog(
            currentPlace = currentPlace,
            recent = recentPlaces,
            onDone = {
                pickingPlace = false
                if (it != null) actions.pickPlace(it)
            },
        )
    }
}

@Composable
private fun Header(
    editing: Boolean,
    onCancel: () -> Unit,
) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        val cancel = stringResource(Res.string.cancel)
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(color(p.surfaceMuted))
                .clickable(role = Role.Button, onClick = onCancel)
                .semantics { contentDescription = cancel },
            contentAlignment = Alignment.Center,
        ) {
            val ink = color(p.text)
            Canvas(Modifier.size(18.dp)) {
                val a = size.width * 0.25f
                val b = size.width * 0.75f
                drawLine(ink, Offset(a, a), Offset(b, b), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(ink, Offset(b, a), Offset(a, b), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Text(
            stringResource(if (editing) Res.string.entry_edit_title else Res.string.entry_title),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Spacer(Modifier.width(44.dp))
    }
}

@Composable
private fun TypeChip(
    label: String,
    tint: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val fill = if (selected) color(tint) else color(p.surface)
    val ink = if (selected) Color.White else color(p.text)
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
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (selected) Color.White else color(tint)))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** A chip's color: the entry's own color for the main types, a quiet gray for the rest. */
private fun typeColor(
    type: EntryType,
    p: Palette,
): Int =
    when (type) {
        EntryType.SIGHTING -> p.sighting
        EntryType.HEFSEK -> p.hefsek
        EntryType.MIKVAH -> p.mikvah
        EntryType.SHAILAH -> p.shailah
        else -> p.textMuted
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

/** The hint over Submit and Submit itself, whose fill shows the countdown. */
@Composable
private fun SubmitArea(
    draft: EntryDraft,
    actions: EntryActions,
) {
    val p = LocalPalette.current
    val tint = typeColor(draft.type, p)
    val ink = if (tint == p.hefsek) color(p.onHefsek) else Color.White
    val hint =
        when {
            draft.place == null -> stringResource(Res.string.hint_needs_place)
            !draft.timeChosen -> stringResource(Res.string.hint_needs_time)
            draft.editing != null -> ""
            draft.autoSave.running -> stringResource(Res.string.hint_counting)
            else -> stringResource(Res.string.hint_paused)
        }
    val seconds = draft.autoSave.secondsShown
    val label =
        when {
            draft.editing != null -> stringResource(Res.string.entry_save)
            seconds != null && draft.complete -> stringResource(Res.string.submit_seconds, seconds.toString())
            else -> stringResource(Res.string.submit)
        }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            hint,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
            color = color(p.textMuted),
            textAlign = TextAlign.Center,
            modifier = Modifier.heightIn(min = 18.dp),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(color(tint).copy(alpha = if (draft.complete) 1f else 0.4f))
                .clickable(enabled = draft.complete, role = Role.Button, onClick = actions::submit),
            contentAlignment = Alignment.Center,
        ) {
            // The part of the countdown already passed, darker, filling in the reading direction.
            Box(
                Modifier
                    .align(if (rtl) Alignment.CenterEnd else Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(draft.autoSave.progress)
                    .background(Color.Black.copy(alpha = 0.22f)),
            )
            Text(
                label,
                color = ink,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
        if (draft.editing != null) {
            // Delete is quiet and comes with Undo, so no confirmation is asked.
            TextButton(onClick = actions::delete, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.entry_delete), color = color(p.textMuted))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(
    initial: LocalDate,
    onDone: (LocalDate?) -> Unit,
) {
    // The picker counts days in UTC milliseconds; only the date is used.
    val state =
        rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
    DatePickerDialog(
        onDismissRequest = { onDone(null) },
        confirmButton = {
            TextButton(onClick = {
                onDone(
                    state.selectedDateMillis?.let {
                        Instant
                            .fromEpochMilliseconds(
                                it,
                            ).toLocalDateTime(TimeZone.UTC)
                            .date
                    },
                )
            }) { Text(stringResource(Res.string.ok)) }
        },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text(stringResource(Res.string.cancel)) } },
    ) { DatePicker(state) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClockDialog(
    initial: LocalTime,
    onDone: (LocalTime?) -> Unit,
) {
    val state =
        rememberTimePickerState(
            initialHour = initial.hour,
            initialMinute = initial.minute,
            is24Hour = stringResource(Res.string.clock_24h) == "true",
        )
    AlertDialog(
        onDismissRequest = { onDone(null) },
        confirmButton = {
            TextButton(
                onClick = { onDone(LocalTime(state.hour, state.minute)) },
            ) { Text(stringResource(Res.string.ok)) }
        },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text(stringResource(Res.string.cancel)) } },
        text = { TimePicker(state) },
    )
}

@Composable
private fun PlaceDialog(
    currentPlace: Place?,
    recent: List<Place>,
    onDone: (Place?) -> Unit,
) {
    val choices = listOfNotNull(currentPlace) + recent.filter { it != currentPlace }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        confirmButton = { TextButton(onClick = { onDone(null) }) { Text(stringResource(Res.string.cancel)) } },
        title = { Text(stringResource(Res.string.entry_location)) },
        text = {
            Column {
                choices.forEach { place ->
                    Text(
                        placeLabel(place, currentPlace),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth().clickable { onDone(place) }.padding(vertical = 14.dp),
                    )
                }
            }
        },
    )
}

private const val TICK_MS = 100L
