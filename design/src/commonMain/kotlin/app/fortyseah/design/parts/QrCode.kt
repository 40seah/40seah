package app.fortyseah.design.parts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.min
import app.fortyseah.design.theme.Sizes
import kotlin.math.floor

/** A QR code's squares, [size] to a side with no margin, from the top left: [get] is true for a dark one. */
class QrModules(
    val size: Int,
    private val dark: (x: Int, y: Int) -> Boolean,
) {
    operator fun get(
        x: Int,
        y: Int,
    ): Boolean = dark(x, y)
}

/** The QR code that says [text], which has to be ASCII, at error correction M. */
expect fun qrModules(text: String): QrModules

/** How many squares wide the margin is that the standard asks for. */
private const val MARGIN = 4

/** The square a QR code is drawn in, or the camera's picture that one is read from, whole on its page. */
@Composable
fun Modifier.codeSquare(): Modifier =
    widthIn(max = min(Sizes.QrCode, LocalPageHeight.current)).fillMaxWidth().aspectRatio(1f)

/** A QR code that says [text], for another phone's camera, whole on its page; a screen reader calls it [description]. */
@Composable
fun QrCode(
    text: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val modules = remember(text) { qrModules(text) }
    Canvas(
        modifier.codeSquare().semantics {
            contentDescription = description
            role = Role.Image
        },
    ) {
        // Dark on white in either theme, as a camera may not read the reverse.
        drawRect(Color.White)
        // Whole pixels, so that no light line shows between two dark squares.
        val square = floor(size.width / (modules.size + 2 * MARGIN))
        val start = floor((size.width - square * modules.size) / 2)
        for (y in 0 until modules.size) {
            for (x in 0 until modules.size) {
                if (modules[x, y]) {
                    drawRect(Color.Black, Offset(start + x * square, start + y * square), Size(square, square))
                }
            }
        }
    }
}
