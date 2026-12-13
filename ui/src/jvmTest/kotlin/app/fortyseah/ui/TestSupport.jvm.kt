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
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.ui.entry.AnswerActions
import app.fortyseah.ui.entry.CountdownActions
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.text.LocalUses24HourClock
import app.fortyseah.ui.text.isRtl
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.today.TodayScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Duration
import kotlin.time.Instant
import androidx.compose.ui.text.intl.Locale as TextLocale

/**
 * For tests that draw screens off screen. The images go to ui/build/screenshots (uploaded by CI) for a person to
 * look at. Each test starts in English; one may switch the language with [inLanguage], and it is put back after.
 * Hebrew is drawn on the 24 hour clock, as a phone in Israel shows it; English and Yiddish on the 12 hour clock.
 */
@OptIn(ExperimentalComposeUiApi::class)
abstract class ScreenshotTests {
    private val out = File(System.getProperty("fortyseah.screenshots") ?: "build/screenshots").also { it.mkdirs() }
    private val savedLocale = Locale.getDefault()

    @BeforeTest
    fun startInEnglish() = Locale.setDefault(Locale.ENGLISH)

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
                CompositionLocalProvider(
                    LocalLayoutDirection provides direction,
                    LocalUses24HourClock provides (Locale.getDefault().language == "he"),
                ) { content() }
            }.use { it.render() }
        File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        return image
    }

    /** [render] in the app's theme, light or [dark]. */
    protected fun themed(
        name: String,
        rtl: Boolean = false,
        dark: Boolean = false,
        width: Int = 390,
        height: Int = 844,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ): Image = render(name, width, height, rtl, fontScale) { FortySeahTheme(dark) { content() } }

    /** [themed] twice, as [name]-light and [name]-dark. */
    protected fun lightAndDark(
        name: String,
        rtl: Boolean = false,
        height: Int = 844,
        content: @Composable () -> Unit,
    ) {
        for (dark in listOf(false, true)) {
            themed("$name-${if (dark) "dark" else "light"}", rtl, dark, height = height, content = content)
        }
    }

    /** Switches the app to the language [tag] and draws [shots] in it, with the tag as the names' suffix. */
    protected fun inLanguage(
        tag: String,
        shots: (suffix: String, rtl: Boolean) -> Unit,
    ) {
        Locale.setDefault(Locale.forLanguageTag(tag))
        shots(tag, isRtl(TextLocale(tag)))
    }

    protected companion object {
        /** Pixels per dp in the images. */
        const val SCALE = 2
    }
}

/** The start of a synthetic history: a sighting on Nov 29, 2026 and a hefsek on Dec 3, in Brooklyn. */
fun LocalStore.addSampleSeparation() {
    entries.add(EntryType.SIGHTING, Instant.parse("2026-11-29T15:00:00Z"), brooklyn)
    entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z"), brooklyn)
}

/** Today as drawn in a test: nothing happens on a tap. */
@Composable
fun TodayShot(
    state: TodayState,
    openShailahs: Int = 0,
) = TodayScreen(state, {}, false, {}, null, {}, openShailahs = openShailahs)

/** A countdown that does nothing, for drawing the screens that have one. */
open class NoCountdownActions : CountdownActions {
    override fun pause() {}

    override fun tick(step: Duration) {}

    override fun submit() {}
}

/** An entry screen that does nothing, for drawing it. */
object NoEntryActions : NoCountdownActions(), EntryActions {
    override fun cancel() {}

    override fun pickType(type: EntryType) {}

    override fun showMore() {}

    override fun pickDate(date: LocalDate) {}

    override fun pickClock(time: LocalTime) {}

    override fun pickPlace(place: Place) {}

    override fun delete() {}
}

/** A shailah card that does nothing, for drawing it. */
object NoAnswerActions : NoCountdownActions(), AnswerActions {
    override fun pick(outcome: ShailahOutcome) {}

    override fun note(text: String) {}

    override fun notYet() {}

    override fun move(step: Int) {}
}
