package app.fortyseah.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.cancel
import app.fortyseah.ui.res.clock_24h
import app.fortyseah.ui.res.ok
import app.fortyseah.ui.theme.Sizes
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The app's date picker. It opens on [initial] when there is one; with [latest], later days cannot be picked.
 * [confirm] names the button that picks. [onDone] gets the date, or null when the dialog is dismissed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(
    initial: LocalDate?,
    latest: LocalDate? = null,
    confirm: String = stringResource(Res.string.ok),
    onDone: (LocalDate?) -> Unit,
) {
    // The picker counts days in UTC milliseconds; only the date is used.
    fun LocalDate.millis() = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = initial?.millis(),
            selectableDates =
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) =
                        latest == null || utcTimeMillis <= latest.millis()

                    override fun isSelectableYear(year: Int) = latest == null || year <= latest.year
                },
        )
    DatePickerDialog(
        onDismissRequest = { onDone(null) },
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onDone(
                        Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date,
                    )
                }
            }) { Text(confirm) }
        },
        dismissButton = { CancelButton { onDone(null) } },
    ) { DatePicker(state) }
}

/** The app's time picker, on the 12 or 24 hour clock of the language. [onDone] gets null when it is dismissed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(
    initial: LocalTime,
    onDone: (LocalTime?) -> Unit,
) {
    val state =
        rememberTimePickerState(initial.hour, initial.minute, is24Hour = stringResource(Res.string.clock_24h) == "true")
    AlertDialog(
        onDismissRequest = { onDone(null) },
        confirmButton = {
            TextButton(
                onClick = { onDone(LocalTime(state.hour, state.minute)) },
            ) { Text(stringResource(Res.string.ok)) }
        },
        dismissButton = { CancelButton { onDone(null) } },
        text = { TimePicker(state) },
    )
}

/** A short list of choices in a dialog, the current one in bold; [onDone] gets null when it is dismissed. */
@Composable
fun <T> ChoiceDialog(
    title: String,
    choices: List<Pair<T, String>>,
    selected: T,
    onDone: (T?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onDone(null) },
        confirmButton = { CancelButton { onDone(null) } },
        title = { Text(title) },
        text = {
            Column {
                choices.forEach { (value, label) ->
                    Text(
                        label,
                        style =
                            MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (value == selected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) { onDone(value) }
                                .semantics { this.selected = value == selected }
                                .heightIn(min = Sizes.Touch)
                                .wrapContentHeight(),
                    )
                }
            }
        },
    )
}

/** A line of text to type, such as a note; [onDone] gets null when it is cancelled. */
@Composable
fun TextDialog(
    title: String,
    initial: String,
    onDone: (String?) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        confirmButton = { TextButton(onClick = { onDone(text) }) { Text(stringResource(Res.string.ok)) } },
        dismissButton = { CancelButton { onDone(null) } },
        title = { Text(title) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth()) },
    )
}

@Composable
private fun CancelButton(onClick: () -> Unit) =
    TextButton(onClick = onClick) { Text(stringResource(Res.string.cancel)) }
