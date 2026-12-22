package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.deleted_explain
import app.fortyseah.ui.res.deleted_none
import app.fortyseah.ui.res.deleted_restore
import app.fortyseah.ui.text.dateTimeText
import app.fortyseah.ui.text.textInPlace
import app.fortyseah.ui.text.typeName
import org.jetbrains.compose.resources.stringResource

/** The Recently deleted card: every deleted entry, most recently deleted first, each with Restore. */
@Composable
fun RecentlyDeleted(model: AppModel) {
    val deleted = remember(model.revision) { model.recentlyDeleted() }
    Note(stringResource(Res.string.deleted_explain))
    if (deleted.isEmpty()) {
        Note(stringResource(Res.string.deleted_none))
        return
    }
    Section(null) {
        deleted.forEach { e ->
            RowFrame(
                typeName(e.type),
                detail = textInPlace(dateTimeText(e.at, e.place.timeZone), e.place),
                trailing = { QuietButton(stringResource(Res.string.deleted_restore), { model.restore(e.id) }) },
            )
        }
    }
}
