package app.fortyseah.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.fortyseah.ui.parts.AppMark
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.parts.sunken
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notify_public
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.OneLine
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** A locked phone with a reminder on it, as it really shows. Silent to a screen reader: the page's note says the same. */
@Composable
internal fun LockedReminder() {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .sunken(fill = p.picture)
            .padding(Space.Section)
            .clearAndSetSemantics {},
        Arrangement.spacedBy(Space.Large),
        Alignment.CenterHorizontally,
    ) {
        OneLine(timeText(LocalTime(16, 3)), MaterialTheme.typography.headlineMedium, color(p.onPicture))
        RowsCard { RowFrame(stringResource(Res.string.notify_public), start = { AppMark(Sizes.IconTile) }) }
    }
}
