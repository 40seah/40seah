package app.fortyseah.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.fortyseah.ui.extras.Celebration
import app.fortyseah.ui.extras.LocalReduceMotion
import app.fortyseah.ui.extras.MikvahPool
import app.fortyseah.ui.extras.SEAH
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import java.util.Locale
import kotlin.test.Test

/** The hidden extras, drawn still (as with animations off) so the images are the same on every run. */
class ExtrasScreenshotTest : ScreenshotTests() {
    @Test
    fun thePoolFillingAndFullAndTheCelebration() {
        Locale.setDefault(Locale.ENGLISH)
        lightAndDark("extras-pool", height = 420) {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                Column(Modifier.fillMaxSize().background(color(LocalPalette.current.background)).padding(Space.Page)) {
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
