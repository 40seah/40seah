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
import app.fortyseah.design.parts.RowFrame
import app.fortyseah.design.parts.RowsCard
import app.fortyseah.design.parts.sunken
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.ui.parts.AppMark
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notify_public
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * A locked phone with a reminder, by the app's icon as on an iPhone; Android has a plain ring there (ADR 0134). Silent
 * to a screen reader: the page's note says the same.
 */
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
        OneLine(timeText(LocalTime(16, 3)), MaterialTheme.typography.headlineMedium, color(p.text))
        RowsCard { RowFrame(stringResource(Res.string.notify_public), start = { AppMark(Sizes.IconTile) }) }
    }
}
