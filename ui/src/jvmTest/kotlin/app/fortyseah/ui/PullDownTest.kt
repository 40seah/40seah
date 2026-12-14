package app.fortyseah.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import app.fortyseah.ui.parts.PullDown
import app.fortyseah.ui.parts.PullDownHandle
import app.fortyseah.ui.theme.FortySeahTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** A strip too wide for one line wraps, and the page opens below its last line rather than over it. */
@OptIn(ExperimentalComposeUiApi::class)
class PullDownTest {
    @Test
    fun aStripThatWrapsOpensThePageBelowItsLastLine() {
        var lastPiece = 0f
        var page = 0f
        val density = Density(1f)
        ImageComposeScene(360, 800, density) {
            FortySeahTheme(false) {
                PullDown({
                    repeat(2) { Box(Modifier.size(150.dp, 48.dp)) }
                    Box(Modifier.size(150.dp, 48.dp).onGloballyPositioned { lastPiece = it.boundsInRoot().bottom })
                }) { toggle ->
                    PullDownHandle(toggle, "Options")
                    Box(Modifier.onGloballyPositioned { page = it.positionInRoot().y })
                }
            }
        }.use { it.tapAndSettle(DpOffset(180.dp, 12.dp), density) }
        assertTrue(lastPiece > 2 * 48, "the third piece wraps to a second line: $lastPiece")
        assertTrue(page >= lastPiece, "the page opens below the strip: $page < $lastPiece")
    }
}
