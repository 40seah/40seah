package app.fortyseah.luach.ui.tour

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import app.fortyseah.design.theme.Space

/** The [widgets], one under another, as large as fits, all by one scale, as they are on the home screen. */
@Composable
internal fun WidgetPictures(widgets: List<@Composable () -> Painter>) =
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pictures = widgets.map { it() }
        val widest = pictures.maxOf { it.intrinsicSize.width }
        val tall = pictures.map { it.intrinsicSize.height }.sum()
        val forGaps = Space.Large * pictures.lastIndex
        with(LocalDensity.current) {
            val scale = minOf(maxWidth.toPx() / widest, (maxHeight - forGaps).toPx() / tall)
            Column(
                Modifier.fillMaxSize(),
                Arrangement.spacedBy(Space.Large, Alignment.CenterVertically),
                Alignment.CenterHorizontally,
            ) {
                // The page's own text says what they are.
                pictures.forEach { Image(it, null, Modifier.size((it.intrinsicSize * scale).toDpSize())) }
            }
        }
    }
