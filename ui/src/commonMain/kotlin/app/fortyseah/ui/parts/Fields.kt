package app.fortyseah.ui.parts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import app.fortyseah.ui.theme.Space

/**
 * Text to type, the full width: under an optional [label], with an optional [hint] while empty. [secret] hides what
 * is typed, for a passphrase; without [oneLine] it grows to more lines, for a note. [action] names the keyboard's
 * enter key, such as Search.
 */
@Composable
fun LineField(
    value: String,
    label: String?,
    hint: String? = null,
    secret: Boolean = false,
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
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions =
            if (secret) {
                KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = action)
            } else {
                KeyboardOptions(imeAction = action)
            },
        modifier = Modifier.fillMaxWidth().padding(vertical = Space.Small),
    )
}
