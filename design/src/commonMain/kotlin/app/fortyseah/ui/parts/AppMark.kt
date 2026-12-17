package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.color

/**
 * The app icon, its ring on its tile, drawn rather than a bitmap; the same on both pages, as the icon is. The app's
 * soft shadow sets the tile off the light page, which is nearly its color.
 */
@Composable
fun AppMark(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val tile = RoundedCornerShape(Corner.AppMark)
    Box(
        modifier
            .size(Sizes.AppMark)
            .softShadow(tile)
            .clip(tile)
            .background(color(p.markBackground)),
        contentAlignment = Alignment.Center,
    ) {
        // As on the icon, the middle of the stroke is half the tile across.
        Box(
            Modifier
                .size(Sizes.AppMark / 2 + Sizes.AppMarkStroke)
                .border(Sizes.AppMarkStroke, color(p.mark), CircleShape),
        )
    }
}
