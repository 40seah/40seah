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
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.ic_launcher_background
import org.jetbrains.compose.resources.painterResource

/** The store's icon on its rounded tile on Welcome; raised, as anything on the page is. */
@Composable
fun AppMark() {
    // Inside the tile's hairline, or the icon's own cream shows past it at the corners.
    Box(Modifier.raised(RoundedCornerShape(Corner.AppMark)).padding(Sizes.Line)) {
        AppIcon(HomeIcon.LETTERS, Sizes.AppMark - Sizes.Line * 2, RoundedCornerShape(Corner.AppMark - Sizes.Line))
    }
}

/** The app's [icon] from the layers of Android's launcher icon, as a row's tile; a full square is the iPhone's image. */
@Composable
internal fun AppIcon(
    icon: HomeIcon,
    size: Dp = Sizes.IconTile,
    shape: Shape = RoundedCornerShape(Corner.Small),
) = Box(Modifier.size(size).clip(shape), Alignment.Center) {
    listOf(Res.drawable.ic_launcher_background, icon.drawing).forEach { layer ->
        Image(painterResource(layer), contentDescription = null, Modifier.requiredSize(size * LAYER_TO_ICON))
    }
}

/** A launcher icon's layers are 108 dp, of which the phone shows the middle 72. */
internal const val LAYER_TO_ICON = 108f / 72
