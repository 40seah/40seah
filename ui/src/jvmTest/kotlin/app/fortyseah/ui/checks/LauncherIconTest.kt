package app.fortyseah.ui.checks

import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.assertContrast
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.parts.AppIcon
import app.fortyseah.ui.parts.LAYER_TO_ICON
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The side of a launcher icon's file, in its units, and of the iPhone's image, in pixels. */
private const val ICON = 1024

/** The app's icons, each drawn at the 1024 pixels the iPhone's has: README.md copies the images it saves there. */
class LauncherIconTest : ScreenshotTests() {
    @Test
    fun theLetterStandsOutOnTheDiscAndTheDiscOnTheTile() {
        drawn(HomeIcon.LETTERS) { icon ->
            val disc = icon.at(256.dp, 435.dp)
            assertContrast("the mem on the disc", icon.at(380.dp, 307.dp), disc, 4.5)
            assertContrast("its geresh on the disc", icon.at(131.dp, 168.dp), disc, 3.0)
            assertContrast("the disc on the tile", disc, icon.at(15.dp, 15.dp), 3.0)
        }
    }

    @Test
    fun everyPlainIconStandsOutOnTheTile() {
        // A point on the drawing of each, in the 1024 units of its file.
        val points =
            mapOf(
                HomeIcon.RING to (512 to 341),
                HomeIcon.CALENDAR to (512 to 400),
                HomeIcon.NOTEBOOK to (470 to 600),
                HomeIcon.PAGE to (512 to 330),
                HomeIcon.CHECK to (468 to 618),
                HomeIcon.DISC to (512 to 512),
            )
        assertEquals(HomeIcon.entries - HomeIcon.LETTERS, points.keys.toList())
        points.forEach { (icon, point) ->
            drawn(icon) { image ->
                // The picture is the middle of the layer, which is larger by LAYER_TO_ICON.
                fun at(unit: Int) = (((unit - ICON / 2) * LAYER_TO_ICON + ICON / 2) / SCALE).dp
                val (x, y) = point
                assertContrast("${icon.name} on the tile", image.at(at(x), at(y)), image.at(15.dp, 15.dp), 3.0)
            }
        }
    }

    /** Saves [icon] as `icon-<its set on the iPhone>` and gives its picture to [read]. */
    private fun drawn(
        icon: HomeIcon,
        read: (Bitmap) -> Unit,
    ) {
        val side = ICON / SCALE
        themed("icon-${icon.onIphone ?: "AppIcon"}", width = side, height = side, read = read) {
            AppIcon(icon, side.dp, RectangleShape)
        }
    }

    /** A phone finds each icon by its name: Android an alias, the iPhone a set. The first alias is on. */
    @Test
    fun eachPhoneHasEveryIcon() {
        val aliases =
            Regex("""<activity-alias.*?</activity-alias>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(SourceScan.file("androidApp/src/main/AndroidManifest.xml").readText())
                .map { it.value }
                .toList()

        fun each(attribute: String) = aliases.map { it.substringAfter("android:$attribute=\"").substringBefore('"') }
        assertEquals(HomeIcon.entries.map { ".${it.onAndroid}" }, each("name"))
        assertEquals(HomeIcon.entries.map { launcherIcon(it) }, each("icon"))
        assertEquals(setOf(".FortySeahActivity"), each("targetActivity").toSet())
        val on = HomeIcon.entries.zip(aliases).filter { (_, alias) -> "enabled=\"false\"" !in alias }
        assertEquals(listOf(HomeIcon.RING), on.map { it.first })
        assertTrue(aliases.all { "android.intent.category.LAUNCHER" in it })

        val sets = SourceScan.firstGroup(Regex("ALTERNATE_APPICON_NAMES: (.+)"), "iosApp/project.yml").split(" ")
        assertEquals(HomeIcon.entries.mapNotNull { it.onIphone }, sets)
        val catalog = SourceScan.file("iosApp/iosApp/Assets.xcassets")
        sets.forEach { assertTrue(catalog.resolve("$it.appiconset/$it.png").isFile, "$it has no image") }
    }

    /** The launcher icon of [icon] in Android's resources; the letters' has the plain name. */
    private fun launcherIcon(icon: HomeIcon) =
        "@mipmap/ic_launcher" + if (icon == HomeIcon.LETTERS) "" else "_${icon.name.lowercase()}"

    /** Compose draws the foreground too and reads no resource named in it, so the other files repeat its outlines. */
    @Test
    fun theOneColorAndNotificationIconsHaveTheSameLetters() {
        val (_, disc, _, mem, geresh) = paths("ic_launcher_foreground")
        assertEquals(listOf(disc + mem + geresh), paths("ic_launcher_monochrome"))
        assertEquals(listOf(mem, geresh), paths("ic_stat_letters"))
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
