package app.fortyseah.design.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.fortyseah.design.model.Palette
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.color

/**
 * The app icon, its ring on its tile, drawn rather than a bitmap and the same on both pages, at any [size]. The tile is
 * raised, as anything on the page is, which also sets it off the light page, nearly its color.
 */
@Composable
fun AppMark(size: Dp = Sizes.AppMark) {
    val scale = size / Sizes.AppMark
    val stroke = Sizes.AppMarkStroke * scale
    Box(
        Modifier
            .size(size)
            .raised(RoundedCornerShape(Corner.AppMark * scale))
            .background(color(Palette.MARK_BACKGROUND)),
        contentAlignment = Alignment.Center,
    ) {
        // As on the icon, the middle of the stroke is half the tile across.
        Box(
            Modifier
                .size(size / 2 + stroke)
                .border(stroke, color(Palette.MARK), CircleShape),
        )
    }
}
