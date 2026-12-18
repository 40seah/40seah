package app.fortyseah.ui.parts

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.fortyseah.ui.JustSaved
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answered_line
import app.fortyseah.ui.res.deleted_line
import app.fortyseah.ui.res.saved_line
import app.fortyseah.ui.res.undo
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/** "Sighting · 2:14 PM   Undo" along the foot of the screen, for about 10 seconds after an entry saves. */
@Composable
fun BoxScope.UndoBar(
    saved: JustSaved,
    onUndo: () -> Unit,
) {
    val p = LocalPalette.current
    Snackbar(
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .padding(Space.Page)
                .semantics { liveRegion = LiveRegionMode.Polite },
        action = { QuietButton(stringResource(Res.string.undo), onUndo, tint = color(p.snackbarAction)) },
        shape = RoundedCornerShape(Corner.Card),
        containerColor = color(p.snackbar),
        contentColor = color(p.onSnackbar),
    ) {
        val answered = saved.answered
        val what = typeName(saved.entry.type)
        val time = timeText(saved.entry.at, saved.entry.place.timeZone)
        Text(
            if (answered != null) {
                stringResource(Res.string.answered_line, what, time, answerName(answered.saved))
            } else {
                stringResource(if (saved.deleted) Res.string.deleted_line else Res.string.saved_line, what, time)
            },
        )
    }
}
