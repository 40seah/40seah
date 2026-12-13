package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.date_line
import app.fortyseah.ui.res.deleted_explain
import app.fortyseah.ui.res.deleted_none
import app.fortyseah.ui.res.deleted_restore
import app.fortyseah.ui.text.dateTimeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/** The Recently deleted card: every deleted entry, most recently deleted first, each with Restore. */
@Composable
fun RecentlyDeleted(model: AppModel) {
    val p = LocalPalette.current
    val deleted = remember(model.revision) { model.recentlyDeleted() }
    Note(stringResource(Res.string.deleted_explain))
    if (deleted.isEmpty()) {
        Note(stringResource(Res.string.deleted_none))
        return
    }
    deleted.forEach { e ->
        val tz = e.place.timeZone
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.date_line, typeName(e.type), dateTimeText(e.at, tz)),
                style = MaterialTheme.typography.bodyLarge,
                color = color(p.text),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { model.restore(e.id) }) {
                Text(stringResource(Res.string.deleted_restore), color = color(p.text))
            }
        }
        HorizontalDivider(color = color(p.border))
    }
}
