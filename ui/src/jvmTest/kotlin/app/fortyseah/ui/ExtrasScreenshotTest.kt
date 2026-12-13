package app.fortyseah.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fortyseah.ui.extras.Celebration
import app.fortyseah.ui.extras.LocalReduceMotion
import app.fortyseah.ui.extras.MikvahPool
import app.fortyseah.ui.extras.SEAH
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import java.util.Locale
import kotlin.test.Test

/** The hidden extras, drawn still (as with animations off) so the images are the same on every run. */
class ExtrasScreenshotTest : ScreenshotTests() {
    @Test
    fun thePoolFillingAndFullAndTheCelebration() {
        Locale.setDefault(Locale.ENGLISH)
        for (dark in listOf(false, true)) {
            val theme = if (dark) "dark" else "light"
            render("extras-pool-$theme", height = 420) {
                FortySeahTheme(dark) {
                    CompositionLocalProvider(LocalReduceMotion provides true) {
                        Column(
                            Modifier.fillMaxSize().background(color(LocalPalette.current.background)).padding(20.dp),
                        ) {
                            MikvahPool(17)
                            MikvahPool(SEAH)
                        }
                    }
                }
            }
            render("extras-celebration-$theme") {
                FortySeahTheme(dark) {
                    CompositionLocalProvider(LocalReduceMotion provides true) {
                        Celebration(onFinished = {}, Modifier.background(color(LocalPalette.current.background)))
                    }
                }
            }
        }
    }
}
