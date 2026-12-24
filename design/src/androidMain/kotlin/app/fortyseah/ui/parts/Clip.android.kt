package app.fortyseah.ui.parts

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.toClipEntry

internal actual fun plainClip(text: String): ClipEntry = ClipData.newPlainText(null, text).toClipEntry()
