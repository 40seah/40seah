package app.fortyseah.design.parts

import android.content.ClipData
import android.content.ClipDescription
import android.os.PersistableBundle
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.toClipEntry

// Marked sensitive, so that Android 13 and later do not show it on screen as it is copied.
internal actual fun plainClip(text: String): ClipEntry =
    ClipData
        .newPlainText(null, text)
        .apply {
            description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
        }.toClipEntry()
