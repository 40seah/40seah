package app.fortyseah.ui.parts

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import app.fortyseah.design.parts.raised
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.Sizes
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.ic_launcher_background
import app.fortyseah.ui.res.ic_launcher_foreground
import org.jetbrains.compose.resources.painterResource

/** The app icon on its rounded tile, the same on both pages, at any [size]; raised, as anything on the page is. */
@Composable
fun AppMark(size: Dp = Sizes.AppMark) {
    val corner = Corner.AppMark * (size / Sizes.AppMark)
    // Inside the tile's hairline, or the icon's own cream shows past it at the corners.
    Box(Modifier.raised(RoundedCornerShape(corner)).padding(Sizes.Line)) {
        AppIcon(size - Sizes.Line * 2, RoundedCornerShape(corner - Sizes.Line))
    }
}

/** The app icon cut to [shape], from the layers of Android's launcher icon; a full square is the iPhone's image. */
@Composable
internal fun AppIcon(
    size: Dp,
    shape: Shape,
) = Box(Modifier.size(size).clip(shape), Alignment.Center) {
    listOf(Res.drawable.ic_launcher_background, Res.drawable.ic_launcher_foreground).forEach { layer ->
        Image(painterResource(layer), contentDescription = null, Modifier.requiredSize(size * LAYER_TO_ICON))
    }
}

/** A launcher icon's layers are 108 dp, of which the phone shows the middle 72. */
private const val LAYER_TO_ICON = 108f / 72
