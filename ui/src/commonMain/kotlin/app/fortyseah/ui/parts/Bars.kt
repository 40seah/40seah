package app.fortyseah.ui.parts

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.fortyseah.ui.JustSaved
import app.fortyseah.ui.Tab
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answered_line
import app.fortyseah.ui.res.deleted_line
import app.fortyseah.ui.res.saved_line
import app.fortyseah.ui.res.undo
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/** The four tabs along the foot of the app; [onSelect] gets the tab tapped. */
@Composable
fun TabBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
) {
    val p = LocalPalette.current
    NavigationBar(Modifier.dropShadow(RectangleShape, softShadow(lift = -1)), containerColor = color(p.surface)) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { LineIconView(tab.icon, LocalContentColor.current, size = Sizes.ToolbarIcon) },
                label = { Text(stringResource(tab.label), style = MaterialTheme.typography.labelSmall) },
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = color(p.text),
                        selectedTextColor = color(p.text),
                        unselectedIconColor = color(p.textMuted),
                        unselectedTextColor = color(p.textMuted),
                        indicatorColor = color(p.surfaceMuted),
                    ),
            )
        }
    }
}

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
