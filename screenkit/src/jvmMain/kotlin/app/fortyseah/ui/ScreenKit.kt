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
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import app.fortyseah.ui.text.LocalUses24HourClock
import app.fortyseah.ui.theme.FortySeahTheme
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.awt.ComponentOrientation
import java.io.File
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/**
 * Images go to the module's build/screenshots (Gradle runs a module's tests in its folder), which CI uploads. Each
 * test starts in English; Hebrew is drawn on the 24 hour clock, as phones in Israel show it.
 */
@OptIn(ExperimentalComposeUiApi::class)
abstract class ScreenshotTests {
    private val out = File("build/screenshots").also { it.mkdirs() }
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
        // Not Compose's ui-test, which the app does not take: on the desktop its font scale and direction overrides
        // throw, so this reads the scene's own semantics.
        it.semanticsOwners.flatMap { owner -> owner.getAllSemanticsNodes(mergingEnabled = false) }.flatMap(read)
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
