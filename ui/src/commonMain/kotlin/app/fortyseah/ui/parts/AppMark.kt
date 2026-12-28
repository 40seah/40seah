package app.fortyseah.ui.parts

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun AppMark(size: Dp = Sizes.AppMark) =
    AppIcon(size, Modifier.raised(RoundedCornerShape(Corner.AppMark * (size / Sizes.AppMark))))

/** The app icon as a full square, from the layers of Android's launcher icon. */
@Composable
internal fun AppIcon(
    size: Dp,
    modifier: Modifier = Modifier,
) = Box(modifier.size(size), Alignment.Center) {
    listOf(Res.drawable.ic_launcher_background, Res.drawable.ic_launcher_foreground).forEach { layer ->
        Image(painterResource(layer), contentDescription = null, Modifier.requiredSize(size * LAYER_TO_ICON))
    }
}

/** A launcher icon's layers are 108 dp, of which the phone shows the middle 72. */
private const val LAYER_TO_ICON = 108f / 72
