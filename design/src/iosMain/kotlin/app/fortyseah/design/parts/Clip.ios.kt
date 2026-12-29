package app.fortyseah.design.parts

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun plainClip(text: String): ClipEntry = ClipEntry.withPlainText(text)
