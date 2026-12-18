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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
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
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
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
        width: Int = PHONE_WIDTH,
        height: Int = PHONE_HEIGHT,
        rtl: Boolean = false,
        fontScale: Float = 1f,
        tap: DpOffset? = null,
        content: @Composable () -> Unit,
    ): Image {
        val density = Density(SCALE.toFloat(), fontScale)
        val image =
            phoneScene(width * SCALE, height * SCALE, density, rtl, content)
                .use { scene -> tap?.let { scene.tapAndSettle(it, density) } ?: scene.render() }
        File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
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
        tap: DpOffset? = null,
        content: @Composable () -> Unit,
    ): Image = render(name, width, height, rtl, fontScale, tap) { FortySeahTheme(dark) { content() } }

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

    /** The text of [key] in the language the test is in. */
    protected fun string(key: StringResource): String = runBlocking { getString(key) }

    /** Switches the app to the language [tag] and draws [shots] in it, with the tag as the names' suffix. */
    protected fun inLanguage(
        tag: String,
        shots: (suffix: String, rtl: Boolean) -> Unit,
    ) {
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        shots(tag, !ComponentOrientation.getOrientation(locale).isLeftToRight)
    }

    /** [inLanguage] in English, Hebrew and Yiddish in turn. */
    protected fun inEveryLanguage(shots: (suffix: String, rtl: Boolean) -> Unit) =
        listOf("en", "he", "yi").forEach { inLanguage(it, shots) }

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
fun <T> composed(
    width: Int = 1,
    height: Int = 1,
    density: Density = Density(1f),
    content: @Composable (keep: (T) -> Unit) -> Unit,
): T {
    val kept = mutableListOf<T>()
    whileComposed(width, height, density, content = { content { kept += it } }) {}
    return kept.last()
}

/**
 * Composes [content] in a [width] by [height] px scene at [density], in the light theme, right to left if [rtl], then
 * hands back what [then] makes of the scene while it is still on screen.
 */
fun <T> whileComposed(
    width: Int = 1,
    height: Int = 1,
    density: Density = Density(1f),
    rtl: Boolean = false,
    content: @Composable () -> Unit,
    then: (ImageComposeScene) -> T,
): T =
    phoneScene(width, height, density, rtl) { FortySeahTheme(false) { content() } }.use {
        it.render()
        then(it)
    }

/** [this] model with the first run finished, so the app shows its tabs. */
fun AppModel.pastFirstRun() = apply { while (setup != null) nextStep() }

/** Draws the app for [model] and presses the phone's Back once: true when the app left it to the phone. */
fun pressBack(model: AppModel): Boolean {
    var toThePhone = false
    val back = DirectNavigationEventInput()
    val phone =
        object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher =
                NavigationEventDispatcher(onBackCompletedFallback = { toThePhone = true }).apply { addInput(back) }
        }
    whileComposed(content = {
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides phone) { App(model) }
    }) { back.backCompleted() }
    return toThePhone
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
    pastPeriodsOffer: Boolean = false,
) = TodayScreen(state, {}, false, {}, null, {}, openShailahs = openShailahs, pastPeriodsOffer = pastPeriodsOffer)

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

/** A phone's size in dp, which [ScreenshotTests.render] draws at unless told otherwise. */
private const val PHONE_WIDTH = 390
private const val PHONE_HEIGHT = 844

/** A scene [width] by [height] px at [density], right to left if [rtl], with Hebrew on the 24 hour clock. */
@OptIn(ExperimentalComposeUiApi::class)
private fun phoneScene(
    width: Int,
    height: Int,
    density: Density,
    rtl: Boolean,
    content: @Composable () -> Unit,
) = ImageComposeScene(width, height, density) {
    CompositionLocalProvider(
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalUses24HourClock provides (Locale.getDefault().language == "he"),
        content = content,
    )
}

/**
 * What [read] finds in each node of the semantics tree of [content], every piece its own node, composed once on a
 * phone in the light theme at [fontScale], right to left if [rtl].
 */
@OptIn(InternalComposeUiApi::class)
fun <T> nodesDrawn(
    rtl: Boolean = false,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
    read: (SemanticsNode) -> List<T>,
): List<T> =
    whileComposed(PHONE_WIDTH, PHONE_HEIGHT, Density(1f, fontScale), rtl, content) {
        // The project has no Compose ui-test dependency, so this walks the scene's own semantics, on the phone scene.
        it.semanticsOwners.flatMap { owner ->
            generateSequence(listOf(owner.unmergedRootSemanticsNode)) { level ->
                level.flatMap { node -> node.children }.takeIf { next -> next.isNotEmpty() }
            }.flatten().flatMap(read).toList()
        }
    }

/** The texts [node] holds. */
fun textsOf(node: SemanticsNode): List<String> =
    node.config
        .getOrNull(SemanticsProperties.Text)
        .orEmpty()
        .map { it.text }

/** The layouts of the texts [node] draws, as drawn: a hidden passphrase's dots, a line's breaks. */
fun layoutsOf(node: SemanticsNode): List<TextLayoutResult> {
    val layouts = mutableListOf<TextLayoutResult>()
    val _ =
        node.config
            .getOrNull(SemanticsActions.GetTextLayoutResult)
            ?.action
            ?.invoke(layouts)
    return layouts
}

/** Every text the semantics tree of [content] holds, composed once in a phone-sized scene in the light theme. */
fun textsDrawn(content: @Composable () -> Unit): List<String> = nodesDrawn(content = content, read = ::textsOf)
