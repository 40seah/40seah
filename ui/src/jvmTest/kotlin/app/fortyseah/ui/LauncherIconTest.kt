package app.fortyseah.ui

import androidx.compose.ui.unit.dp
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.ui.model.assertContrast
import app.fortyseah.ui.parts.AppIcon
import org.jetbrains.skia.Bitmap
import kotlin.test.Test

/** The app icon, drawn at the 1024 pixels the iPhone's has: README.md copies the image it saves there. */
class LauncherIconTest : ScreenshotTests() {
    @Test
    fun theLetterStandsOutOnTheDiscAndTheDiscOnTheTile() =
        themed("app-icon", width = SIDE, height = SIDE, read = { icon ->
            val disc = icon.at(0.5f, 0.85f)
            assertContrast("the mem on the disc", icon.at(0.73f, 0.6f), disc, 4.5)
            assertContrast("its geresh on the disc", icon.at(0.25f, 0.3f), disc, 3.0)
            assertContrast("the disc on the tile", disc, icon.at(0.03f, 0.03f), 3.0)
        }) { AppIcon(SIDE.dp) }

    /** The color [x] across and [y] down, each a part of the icon's side. */
    private fun Bitmap.at(
        x: Float,
        y: Float,
    ): Int = getColor((x * width).toInt(), (y * height).toInt()) and 0xFFFFFF

    private companion object {
        /** In dp, drawn at two pixels each. */
        const val SIDE = 512
    }
}
