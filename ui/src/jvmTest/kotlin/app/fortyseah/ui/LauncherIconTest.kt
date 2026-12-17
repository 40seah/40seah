package app.fortyseah.ui

import app.fortyseah.ui.model.Palette
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app mark on Welcome draws the launcher icon's colors, which androidApp keeps in its own resources. */
class LauncherIconTest {
    private fun res(path: String) = File(SourceScan.root, "androidApp/src/main/res/$path").readText()

    private fun rgb(argb: String) = argb.takeLast(6).toInt(16)

    @Test
    fun theMarkHasTheLauncherIconsRingAndTile() {
        val tile = Regex("""name="ic_launcher_background">#(\w+)<""").find(res("values/colors.xml"))!!
        val ring = Regex("""strokeColor="#(\w+)"""").find(res("drawable/ic_launcher_foreground.xml"))!!
        assertEquals(rgb(tile.groupValues[1]), Palette.MARK_BACKGROUND)
        assertEquals(rgb(ring.groupValues[1]), Palette.MARK)
    }
}
