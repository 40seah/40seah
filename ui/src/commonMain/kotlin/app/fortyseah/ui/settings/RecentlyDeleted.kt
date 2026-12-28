package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.RowFrame
import app.fortyseah.design.parts.Section
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.deleted_explain
import app.fortyseah.ui.res.deleted_none
import app.fortyseah.ui.res.deleted_restore
import app.fortyseah.ui.text.textInPlace
import app.fortyseah.ui.text.typeName
import org.jetbrains.compose.resources.stringResource

/** The Recently deleted card: every deleted entry, most recently deleted first, each with Restore. */
@Composable
fun RecentlyDeleted(model: AppModel) {
    val deleted = remember(model.revision) { model.records.recentlyDeleted() }
    Note(stringResource(Res.string.deleted_explain))
    if (deleted.isEmpty()) {
        Note(stringResource(Res.string.deleted_none))
        return
    }
    Section(null) {
        deleted.forEach { e ->
            val at =
                if (e.type.hasTime) {
                    dateTimeText(e.at, e.place.timeZone)
                } else {
                    shortDateText(model.calendar.entryDay(e.type, e.at, e.place))
                }
            RowFrame(
                typeName(e.type),
                detail = textInPlace(at, e.place),
                trailing = { QuietButton(stringResource(Res.string.deleted_restore), { model.records.restore(e.id) }) },
            )
        }
    }
}
