package app.fortyseah.design.parts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import kotlinx.coroutines.launch

/** [text] as the clipboard takes it: Compose builds an entry only from each phone's own type. */
internal expect fun plainClip(text: String): ClipEntry

/** Copies a text to the phone's clipboard, then calls `onCopied`. */
@Composable
fun textCopier(): (text: String, onCopied: () -> Unit) -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    return { text, onCopied ->
        scope.launch {
            clipboard.setClipEntry(plainClip(text))
            onCopied()
        }
    }
}
