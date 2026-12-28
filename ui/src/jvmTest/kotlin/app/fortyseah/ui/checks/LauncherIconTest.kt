package app.fortyseah.ui.checks

import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.assertContrast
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

    /** Compose draws the foreground too and reads no resource named in it, so the other files repeat its outlines. */
    @Test
    fun theOneColorAndNotificationIconsHaveTheSameLetters() {
        val (_, disc, _, mem, geresh) = paths("ic_launcher_foreground")
        assertEquals(listOf(disc + mem + geresh), paths("ic_launcher_monochrome"))
        assertEquals(listOf(mem, geresh), paths("ic_stat_reminder"))
    }

    @Test
    fun aNotificationHasTheVioletOfTheDisc() {
        val disc = inResource("drawable/ic_launcher_foreground", """endColor="([^"]+)"""")
        assertEquals(disc, inResource("values/colors", """name="notification">([^<]+)<"""))
    }

    /** The paths Android's [icon] draws, in order, without their line breaks. */
    private fun paths(icon: String): List<String> =
        inResource("drawable/$icon", """pathData="([^"]+)"""").map { it.replace(Regex("""\n\s*"""), "") }

    /** What the group of [pattern] finds in Android's resource [file], in order. */
    private fun inResource(
        file: String,
        pattern: String,
    ): List<String> =
        Regex(pattern)
            .findAll(SourceScan.file("androidApp/src/main/res/$file.xml").readText())
            .map { it.groupValues[1] }
            .toList()
}
