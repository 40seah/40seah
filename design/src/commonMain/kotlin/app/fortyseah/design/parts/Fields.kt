package app.fortyseah.design.parts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import app.fortyseah.design.theme.Space

private val fieldModifier = Modifier.fillMaxWidth().padding(vertical = Space.Small)

/** Without [oneLine] it grows for a note. [action] names the keyboard's enter key. */
@Composable
fun LineField(
    value: String,
    label: String?,
    hint: String? = null,
    oneLine: Boolean = true,
    action: ImeAction = ImeAction.Default,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = oneLine,
        label = label?.let { { Text(it) } },
        placeholder = hint?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(imeAction = action),
        modifier = fieldModifier,
    )
}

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
        modifier = fieldModifier,
    )
}
