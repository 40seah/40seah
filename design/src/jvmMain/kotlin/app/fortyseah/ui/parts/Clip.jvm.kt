package app.fortyseah.ui.parts

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import java.awt.datatransfer.StringSelection

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun plainClip(text: String): ClipEntry = ClipEntry(StringSelection(text))
