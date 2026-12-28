package app.fortyseah.ui.checks

import app.fortyseah.design.model.Palette
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app mark on Welcome draws the launcher icon's colors, which androidApp keeps in its own resources. */
class LauncherIconTest {
    private fun res(
        pattern: String,
        path: String,
    ) = SourceScan.firstGroup(Regex(pattern), "androidApp/src/main/res/$path")

    private fun rgb(argb: String) = argb.takeLast(6).toInt(16)

    @Test
    fun theMarkHasTheLauncherIconsRingAndTile() {
        val tile = res("""name="ic_launcher_background">#(\w+)<""", "values/colors.xml")
        val ring = res("""strokeColor="#(\w+)"""", "drawable/ic_launcher_foreground.xml")
        assertEquals(rgb(tile), Palette.MARK_BACKGROUND)
        assertEquals(rgb(ring), Palette.MARK)
    }
}
