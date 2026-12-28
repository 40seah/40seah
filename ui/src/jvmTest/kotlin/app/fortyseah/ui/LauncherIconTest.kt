package app.fortyseah.ui

import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.ui.model.assertContrast
import app.fortyseah.ui.parts.AppIcon
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app icon, drawn at the 1024 pixels the iPhone's has: README.md copies the image it saves there. */
class LauncherIconTest : ScreenshotTests() {
    @Test
    fun theLetterStandsOutOnTheDiscAndTheDiscOnTheTile() {
        val side = 1024 / SCALE
        themed("app-icon", width = side, height = side, read = { icon ->
            val disc = icon.at(256.dp, 435.dp)
            assertContrast("the mem on the disc", icon.at(380.dp, 307.dp), disc, 4.5)
            assertContrast("its geresh on the disc", icon.at(131.dp, 168.dp), disc, 3.0)
            assertContrast("the disc on the tile", disc, icon.at(15.dp, 15.dp), 3.0)
        }) { AppIcon(side.dp, RectangleShape) }
    }

    /** A vector cannot cut one path out of another, so the one-color icon holds the letters a second time. */
    @Test
    fun theOneColorIconIsTheDiscWithTheSameLettersCutOut() {
        val (_, disc, _, mem, geresh) = paths("foreground")
        assertEquals(listOf(disc + mem + geresh), paths("monochrome"))
    }

    /** The paths the [layer] of the launcher icon draws, in order, without their line breaks. */
    private fun paths(layer: String): List<String> =
        Regex("""pathData="([^"]+)"""")
            .findAll(SourceScan.file("androidApp/src/main/res/drawable/ic_launcher_$layer.xml").readText())
            .map { it.groupValues[1].replace(Regex("""\n\s*"""), "") }
            .toList()
}
