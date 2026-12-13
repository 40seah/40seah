package app.fortyseah.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * [text], centred, that may wrap between words but never inside one: where its longest word would not fit the
 * width at [style]'s size, the whole text steps down a point at a time, to the smallest size in the theme at most.
 * For a short label in a fixed space, such as the round button's.
 */
@Composable
fun WholeWords(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val smallest = MaterialTheme.typography.labelSmall.fontSize
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val size =
            remember(text, style, width, measurer) {
                val words = text.split(' ').filter { it.isNotEmpty() }

                fun fits(size: TextUnit) =
                    words.all {
                        measurer
                            .measure(
                                it,
                                style.copy(fontSize = size),
                                softWrap = false,
                            ).size.width <= width
                    }
                var size = style.fontSize
                while (size.value > smallest.value && !fits(size)) size = (size.value - 1).sp
                size
            }
        Text(text, style = style.copy(fontSize = size), color = color, textAlign = TextAlign.Center)
    }
}
