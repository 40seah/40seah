package app.fortyseah.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.wholePage
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.ui.extras.Celebration
import app.fortyseah.ui.extras.MikvahPool
import app.fortyseah.ui.extras.SEAH
import kotlin.test.Test

/** The hidden extras, drawn still (as with animations off) so the images are the same on every run. */
class ExtrasScreenshotTest : ScreenshotTests() {
    @Test
    fun thePoolFillingAndFullAndTheCelebration() {
        lightAndDark("extras-pool", height = 420) {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                Column(Modifier.wholePage().padding(Space.Page)) {
                    MikvahPool(17)
                    MikvahPool(SEAH)
                }
            }
        }
        lightAndDark("extras-celebration") {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                Celebration(onFinished = {}, Modifier.background(color(LocalPalette.current.background)))
            }
        }
    }
}
