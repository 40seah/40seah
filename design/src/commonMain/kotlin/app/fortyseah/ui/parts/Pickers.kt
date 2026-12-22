package app.fortyseah.ui.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.go_to_date
import app.fortyseah.design.res.ok
import app.fortyseah.engine.time.hebrewDate
import app.fortyseah.engine.time.utcDate
import app.fortyseah.ui.text.LocalUses24HourClock
import app.fortyseah.ui.text.hebrewDateText
import app.fortyseah.ui.text.hebrewSpan
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.yearMonth
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The app's date picker, on [initial] and the month of [shows], with no day before [earliest] or after [latest]. Material's
 * picker is civil only, so its title and headline add the Hebrew dates (ADR 0038). [onDone] gets the date or null.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(
    initial: LocalDate?,
    shows: LocalDate? = initial,
    earliest: LocalDate? = null,
    latest: LocalDate? = null,
    confirm: String = stringResource(Res.string.ok),
    onDone: (LocalDate?) -> Unit,
) {
    val years = DatePickerDefaults.YearRange
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = initial?.millis(),
            initialDisplayedMonthMillis = shows?.millis(),
            yearRange = (earliest?.year ?: years.first)..(latest?.year ?: years.last),
            selectableDates =
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) =
                        utcTimeMillis.utcDate().let {
                            (earliest == null || it >= earliest) &&
                                (latest == null || it <= latest)
                        }
                },
        )
    val formatter = remember { DatePickerDefaults.dateFormatter() }
    DatePickerDialog(
        onDismissRequest = { onDone(null) },
        confirmButton = { QuietButton(confirm, { state.selectedDateMillis?.let { onDone(it.utcDate()) } }) },
        dismissButton = { CancelButton { onDone(null) } },
    ) {
        DatePicker(
            state,
            dateFormatter = formatter,
            title = {
                // The Hebrew months the month on show spans, in place of "Select date".
                val month = state.displayedMonthMillis.utcDate().yearMonth
                Text(
                    hebrewSpan(month.firstDay.hebrewDate(), month.lastDay.hebrewDate()),
                    titleSides.padding(top = Space.Large),
                )
            },
            headline = {
                Column(titleSides.padding(bottom = Space.Medium)) {
                    DatePickerDefaults.DatePickerHeadline(state.selectedDateMillis, state.displayMode, formatter)
                    state.selectedDateMillis?.let {
                        Text(
                            hebrewDateText(it.utcDate().hebrewDate()),
                            style = MaterialTheme.typography.titleMedium,
                            color = color(LocalPalette.current.textMuted),
                        )
                    }
                }
            },
        )
    }
}

/**
 * The calendar icon that opens [DateDialog] for paged screens: on [selected], showing it if it is on [shown] (the
 * page's days), else the page's first day. Only days in [reach] can be picked; [onPick] gets the day chosen.
 */
@Composable
fun GoToDate(
    selected: () -> LocalDate?,
    shown: () -> ClosedRange<LocalDate>,
    reach: () -> ClosedRange<LocalDate>,
    onPick: (LocalDate) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    IconAction(LineIcon.CALENDAR, stringResource(Res.string.go_to_date), { picking = true }, filled = true)
    if (picking) {
        val day = selected()
        val page = shown()
        val days = reach()
        DateDialog(day, day?.takeIf { it in page } ?: page.start, days.start, days.endInclusive) { date ->
            picking = false
            date?.let(onPick)
        }
    }
}

/** Material's own title and headline margins, which it keeps internal. */
private val titleSides = Modifier.padding(start = Space.Section, end = Space.Medium)

/** The picker counts days in UTC milliseconds; only the date is used. */
private fun LocalDate.millis() = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun Long.utcDate() = Instant.fromEpochMilliseconds(this).utcDate()

/** The app's time picker, on the phone's 12 or 24 hour clock. [onDone] gets null when it is dismissed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(
    initial: LocalTime,
    onDone: (LocalTime?) -> Unit,
) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = LocalUses24HourClock.current)
    OkCancelDialog(null, stringResource(Res.string.ok), { onDone(LocalTime(state.hour, state.minute)) }, {
        onDone(null)
    }) { TimePicker(state) }
}

/**
 * A short list of choices in a dialog, under an optional [note], the current one in bold; [onDone] gets null when it
 * is dismissed. A [last] line, with what it does, opens something else to choose from, such as a search.
 */
@Composable
fun <T> ChoiceDialog(
    title: String,
    choices: List<Pair<T, String>>,
    selected: T,
    note: String? = null,
    last: Pair<String, () -> Unit>? = null,
    onDone: (T?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onDone(null) },
        confirmButton = { CancelButton { onDone(null) } },
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup()) {
                note?.let { Text(plainTerms(it), Modifier.padding(bottom = Space.Small)) }
                choices.forEach { (value, label) ->
                    val chosen = value == selected
                    ChoiceLine(label, Modifier.selectable(chosen, role = Role.RadioButton) { onDone(value) }, chosen)
                }
                last?.let { (label, open) -> ChoiceLine(label, Modifier.press(open)) }
            }
        },
    )
}

/** A line of [ChoiceDialog], tapped through [tap], in bold when it is the current choice. */
@Composable
private fun ChoiceLine(
    label: String,
    tap: Modifier,
    bold: Boolean = false,
) = Text(
    label,
    Modifier
        .fillMaxWidth()
        .then(tap)
        .heightIn(min = Sizes.Touch)
        .wrapContentHeight(),
    style =
        MaterialTheme.typography.bodyLarge.copy(
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        ),
)

/** A line of text to type, such as a note; [onDone] gets null when it is cancelled. */
@Composable
fun TextDialog(
    title: String,
    initial: String,
    onDone: (String?) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    OkCancelDialog(title, stringResource(Res.string.ok), { onDone(text) }, { onDone(null) }) {
        LineField(text, label = null, oneLine = false) { text = it }
    }
}

/**
 * Asks before a step that changes much, such as resetting Custom: the call it gives holds a value while [lines] ask
 * about it, and runs [onConfirm] with it only on [confirm]. A turn of the phone closes it unanswered.
 */
@Composable
fun <T : Any> askFirst(
    title: String,
    confirm: String,
    lines: @Composable (T) -> List<String>,
    onConfirm: (T) -> Unit,
): (T) -> Unit {
    var pending by remember { mutableStateOf<T?>(null) }
    pending?.let { value ->
        OkCancelDialog(title, confirm, {
            pending = null
            onConfirm(value)
        }, { pending = null }) {
            // A term shows as its plain words: its explanation would open under the dialog.
            Column(verticalArrangement = Arrangement.spacedBy(Space.Small)) {
                lines(value).forEach { Text(plainTerms(it)) }
            }
        }
    }
    return { pending = it }
}

/**
 * Something she has to answer: only [confirm] or the [other] button closes it, not Back, a tap outside or a double tap
 * on the window before. An [icon] sits beside the [title], in the warning color.
 */
@Composable
fun NoticeDialog(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    other: String? = null,
    onOther: () -> Unit = {},
    icon: LineIcon? = null,
    content: @Composable () -> Unit,
) {
    val doubleTap = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var ready by remember { mutableStateOf(false) }
    // Counted in frames, not with delay, so it starts once the window is drawn.
    LaunchedEffect(Unit) {
        val opened = withFrameMillis { it }
        while (!ready) withFrameMillis { ready = it - opened >= doubleTap }
    }
    val answer = { press: () -> Unit -> { if (ready) press() } }
    AlertDialog(
        onDismissRequest = {},
        // All of it scrolls: on a short screen at the largest text the title alone would push the buttons out of reach.
        modifier = Modifier.verticalScroll(rememberScrollState()),
        confirmButton = { QuietButton(confirm, answer(onConfirm)) },
        dismissButton = other?.let { { QuietButton(it, answer(onOther)) } },
        // The content sits in the title's place: in a dialog that scrolls, Material leaves its text's place no height.
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.Large)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Space.Small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    icon?.let { LineIconView(it, color(LocalPalette.current.warning)) }
                    Text(title)
                }
                CompositionLocalProvider(LocalContentColor provides AlertDialogDefaults.textContentColor) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium, content)
                }
            }
        },
    )
}

/** The dialog a step is asked or typed in: an optional [title], [content], Cancel and the [confirm] button. */
@Composable
private fun OkCancelDialog(
    title: String?,
    confirm: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    content: @Composable () -> Unit,
) = AlertDialog(
    onDismissRequest = onCancel,
    confirmButton = { QuietButton(confirm, onConfirm) },
    dismissButton = { CancelButton(onCancel) },
    title = title?.let { { Text(it) } },
    text = content,
)

@Composable
private fun CancelButton(onClick: () -> Unit) = QuietButton(stringResource(Res.string.cancel), onClick)
