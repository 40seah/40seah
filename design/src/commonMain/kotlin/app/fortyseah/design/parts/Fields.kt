package app.fortyseah.design.parts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.clear
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import org.jetbrains.compose.resources.stringResource

private val fieldModifier = Modifier.fillMaxWidth().padding(vertical = Space.Small)

/** Material's colors for a field, but while typing: its label, outline and cursor are the accent, too dim in the dark. */
@Composable
internal fun fieldColors(): TextFieldColors {
    val typing = color(LocalPalette.current.accentText)
    return OutlinedTextFieldDefaults.colors(
        focusedLabelColor = typing,
        focusedBorderColor = typing,
        cursorColor = typing,
    )
}

/** Without [oneLine] it grows for a note. */
@Composable
fun LineField(
    value: String,
    label: String?,
    hint: String? = null,
    oneLine: Boolean = true,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = oneLine,
        label = label?.let { { Text(it) } },
        placeholder = hint?.let { { Text(it) } },
        colors = fieldColors(),
        modifier = fieldModifier,
    )
}

/**
 * What to look for, on the page that shows what is found under it. Not Material's `SearchBar`, which shows it over the
 * page and is gone once one is opened, so Back would not come back to the list.
 */
@Composable
fun SearchField(
    query: String,
    label: String,
    onChange: (String) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        label = { Text(label) },
        leadingIcon = { LineIconView(LineIcon.SEARCH, color(LocalPalette.current.textMuted)) },
        trailingIcon = {
            if (query.isNotEmpty()) IconAction(LineIcon.CLOSE, stringResource(Res.string.clear), { onChange("") })
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        // It finds as one types, so the key has only the keyboard to put away.
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        colors = fieldColors(),
        modifier = fieldModifier,
    )
}

/** What the [SearchField] over it [found], a [row] for each, or [none], which a screen reader says as it comes. */
@Composable
fun <T> FoundRows(
    found: List<T>,
    none: String,
    row: @Composable (T) -> Unit,
) = if (found.isEmpty()) Note(none, Modifier.sayChanges()) else RowsCard { found.forEach { row(it) } }

/**
 * A passphrase, hidden but for the last letter typed when the phone allows it. [note] sits under the field, in the
 * error color with [error]; an empty one keeps a line, so a one-line note that comes and goes moves nothing below.
 */
@Composable
fun SecretField(
    state: TextFieldState,
    label: String,
    note: String? = null,
    error: Boolean = false,
    action: ImeAction = ImeAction.Done,
) {
    OutlinedSecureTextField(
        state = state,
        label = { Text(label) },
        supportingText = note?.let { { Text(it) } },
        isError = error,
        // Material's own options are private, so the password keyboard and no autocorrect are restated beside [action].
        keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = action),
        colors = fieldColors(),
        modifier = fieldModifier,
    )
}
