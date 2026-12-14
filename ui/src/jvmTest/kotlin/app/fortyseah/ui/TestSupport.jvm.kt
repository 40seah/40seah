package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import app.fortyseah.data.LocalStore
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.entry.AnswerActions
import app.fortyseah.ui.entry.CountdownActions
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.text.LocalUses24HourClock
import app.fortyseah.ui.text.isRtl
import app.fortyseah.ui.text.typeNameResource
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.today.TodayScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant
import androidx.compose.ui.text.intl.Locale as TextLocale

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
     * phone's font-size setting: 2 is the largest text a screen has to hold.
     */
    protected fun render(
        name: String,
        width: Int = PHONE_WIDTH,
        height: Int = PHONE_HEIGHT,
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
        image.savePng(File(out, "$name.png"))
        return image
    }

    /** [render] in the app's theme, light or [dark]. */
    protected fun themed(
        name: String,
        rtl: Boolean = false,
        dark: Boolean = false,
        width: Int = PHONE_WIDTH,
        height: Int = PHONE_HEIGHT,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ): Image = render(name, width, height, rtl, fontScale) { FortySeahTheme(dark) { content() } }

    /** [themed] twice, as [name]-light and [name]-dark. */
    protected fun lightAndDark(
        name: String,
        rtl: Boolean = false,
        height: Int = PHONE_HEIGHT,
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

        /** A phone's screen, in dp. */
        const val PHONE_WIDTH = 390
        const val PHONE_HEIGHT = 844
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

/** The sample separation, with two shailos waiting for an answer: a bedikah on Shabbos and a stain on Sunday. */
fun LocalStore.addSampleShailos() {
    add(sampleSeparation())
    val shailos = listOf("2026-12-05T14:05:00Z" to ShailahKind.BEDIKAH, "2026-12-06T15:20:00Z" to ShailahKind.STAIN)
    for ((at, kind) in shailos) {
        entries.add(EntryType.SHAILAH, Instant.parse(at), TestPlaces.brooklyn, kind = kind)
    }
}

/** Sunday Dec 6, 11 AM in Brooklyn: day 3 of the sample separation's seven days. */
val duringTheSevenDays: Instant = Instant.parse("2026-12-06T16:00:00Z")

/** Monday Dec 14, 10 AM in Brooklyn: permitted, four days after the sample cycle's mikvah. */
val afterTheCycle: Instant = Instant.parse("2026-12-14T15:00:00Z")

/** The app's model over [store] on [clock], with the phone in Brooklyn. */
fun modelInBrooklyn(
    store: LocalStore,
    clock: Clock,
    platform: Platform = NoPlatform,
): AppModel = AppModel(store, platform, clock).also { it.currentPlace = TestPlaces.brooklyn }

/** The round button that records [type], found by what it says to a screen reader. */
fun recordButton(type: EntryType): SemanticsMatcher =
    hasContentDescription(
        composed { it(stringResource(Res.string.record_action, stringResource(typeNameResource(type)))) },
    )

fun Image.savePng(file: File) = file.writeBytes(encodeToData(EncodedImageFormat.PNG)!!.bytes)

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
