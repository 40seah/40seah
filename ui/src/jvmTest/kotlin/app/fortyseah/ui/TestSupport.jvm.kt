package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import app.fortyseah.data.LocalStore
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.testing.History
import app.fortyseah.ui.entry.AnswerActions
import app.fortyseah.ui.entry.CountdownActions
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.text.LocalUses24HourClock
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.today.TodayScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.awt.ComponentOrientation
import java.io.File
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Duration

/**
 * Images go to ui/build/screenshots, which CI uploads. Each test starts in English; Hebrew is drawn on the 24 hour
 * clock, as phones in Israel show it.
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
     * phone's font-size setting: 2 is the largest text a screen has to hold. With [tap], drawn once what it opens settles.
     */
    protected fun render(
        name: String,
        width: Int = 390,
        height: Int = 844,
        rtl: Boolean = false,
        fontScale: Float = 1f,
        tap: DpOffset? = null,
        content: @Composable () -> Unit,
    ): Image {
        val density = Density(SCALE.toFloat(), fontScale)
        val image =
            ImageComposeScene(width * SCALE, height * SCALE, density) {
                val direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(
                    LocalLayoutDirection provides direction,
                    LocalUses24HourClock provides (Locale.getDefault().language == "he"),
                ) { content() }
            }.use { scene -> tap?.let { scene.tapAndSettle(it, density) } ?: scene.render() }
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
        tap: DpOffset? = null,
        content: @Composable () -> Unit,
    ): Image = render(name, width, height, rtl, fontScale, tap) { FortySeahTheme(dark) { content() } }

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
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        shots(tag, !ComponentOrientation.getOrientation(locale).isLeftToRight)
    }

    /** Taps [at] with a finger, then draws frames until what it set going has settled. */
    private fun ImageComposeScene.tapAndSettle(
        at: DpOffset,
        density: Density,
    ): Image {
        render()
        val px = with(density) { Offset(at.x.toPx(), at.y.toPx()) }
        sendPointerEvent(PointerEventType.Press, px, type = PointerType.Touch)
        sendPointerEvent(PointerEventType.Release, px, type = PointerType.Touch)
        // Two seconds of frames at 60 a second: long enough for any of the app's motion to settle.
        return (1..120).map { render(it * 16_666_667L) }.last()
    }

    protected companion object {
        /** Pixels per dp in the images. */
        const val SCALE = 2
    }
}

/** Composes [content] once in a [width] by [height] px scene, in the light theme, and hands back the last value it kept. */
@OptIn(ExperimentalComposeUiApi::class)
fun <T> composed(
    width: Int = 1,
    height: Int = 1,
    density: Density = Density(1f),
    content: @Composable (keep: (T) -> Unit) -> Unit,
): T {
    val kept = mutableListOf<T>()
    ImageComposeScene(width, height, density) { FortySeahTheme(false) { content { kept += it } } }.use { it.render() }
    return kept.last()
}

fun LocalStore.add(history: History) =
    history.entries.forEach {
        require(it.countsForVestos && !it.aboutBedikah) { "add() saves only the type, time, place and outcome" }
        entries.add(it.type, it.at, it.place, outcome = it.outcome)
    }

/** Today as drawn in a test: nothing happens on a tap. */
@Composable
fun TodayShot(
    state: TodayState,
    openShailahs: Int = 0,
) = TodayScreen(state, {}, false, {}, null, {}, openShailahs = openShailahs)

/** A countdown that does nothing, for drawing the screens that have one. */
object NoCountdownActions : CountdownActions {
    override fun pause() {}

    override fun tick(step: Duration) {}

    override fun submit() {}
}

/** An entry screen that does nothing, for drawing it. */
object NoEntryActions : EntryActions {
    override fun cancel() {}

    override fun pickType(type: EntryType) {}

    override fun showMore() {}

    override fun pickDate(date: LocalDate) {}

    override fun pickClock(time: LocalTime) {}

    override fun pickPlace(to: Place) {}

    override fun deleteEditing() {}
}

/** A shailah card that does nothing, for drawing it. */
object NoAnswerActions : AnswerActions {
    override fun pickAnswer(outcome: ShailahOutcome) {}

    override fun editAnswerNote(note: String) {}

    override fun cancel() {}

    override fun moveAnswer(step: Int) {}
}

/** Every text the semantics tree of [content] holds, composed once in a phone-sized scene in the light theme. */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
fun textsDrawn(content: @Composable () -> Unit): List<String> =
    ImageComposeScene(390, 844, Density(1f)) { FortySeahTheme(false) { content() } }.use { scene ->
        scene.render()
        scene.semanticsOwners.flatMap { owner ->
            owner.rootSemanticsNode.let { root ->
                generateSequence(listOf(root)) { level -> level.flatMap { it.children }.takeIf { it.isNotEmpty() } }
                    .flatten()
                    .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
                    .map { it.text }
            }
        }
    }
