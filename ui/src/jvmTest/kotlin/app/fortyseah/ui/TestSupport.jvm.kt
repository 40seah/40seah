package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.entry.EntryActions
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.time.Clock
import kotlin.time.Duration

/** An empty database in memory, gone when the test ends. */
fun testStore(clock: Clock): LocalStore = LocalStore(openDriver(":memory:"), clock)

/**
 * For tests that draw screens off screen. The images go to ui/build/screenshots (uploaded by CI) for a person to
 * look at. A test may switch the language with `Locale.setDefault`; it is put back after each test.
 */
@OptIn(ExperimentalComposeUiApi::class)
abstract class ScreenshotTests {
    private val out = File(System.getProperty("fortyseah.screenshots") ?: "build/screenshots").also { it.mkdirs() }
    private val savedLocale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(savedLocale)

    /**
     * Draws [content] at a phone's size, or [width] by [height], and saves it as [name].png. [fontScale] is the
     * phone's font-size setting: 2 is the largest text a screen has to hold.
     */
    protected fun render(
        name: String,
        width: Int = 390,
        height: Int = 844,
        rtl: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ): Image {
        val image =
            ImageComposeScene(width * SCALE, height * SCALE, Density(SCALE.toFloat(), fontScale)) {
                val direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides direction) { content() }
            }.use { it.render() }
        File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        return image
    }

    protected companion object {
        /** Pixels per dp in the images. */
        const val SCALE = 2
    }
}

/** An entry screen that does nothing, for drawing it. */
object NoEntryActions : EntryActions {
    override fun pause() {}

    override fun tick(step: Duration) {}

    override fun submit() {}

    override fun cancel() {}

    override fun pickType(type: EntryType) {}

    override fun showMore() {}

    override fun pickDate(date: LocalDate) {}

    override fun pickClock(time: LocalTime) {}

    override fun pickPlace(place: Place) {}

    override fun delete() {}
}
