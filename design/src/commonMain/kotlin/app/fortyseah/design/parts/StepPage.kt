@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.fortyseah.design.parts

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.graphics.shapes.RoundedPolygon
import app.fortyseah.design.model.Progress
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.skip
import app.fortyseah.design.res.step_of
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.SHARED_ROW_FONT_SCALE
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.WholeWords
import app.fortyseah.design.theme.color
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One of a few pages gone through in order, such as setup's: a [picture], a large [title] and a [line] under it, then
 * [content], with its button, if any, always at the foot. The keyboard, a short window and large text hide the picture.
 */
@Composable
fun StepPage(
    title: String,
    line: String?,
    onBack: (() -> Unit)?,
    bottom: (@Composable () -> Unit)?,
    picture: (@Composable () -> Unit)?,
    progress: Progress? = null,
    onSkip: (() -> Unit)? = null,
    centered: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    PageFrame({ StepHeader(onBack, progress, onSkip) }, bottom) { roomy ->
        if (roomy && picture != null) {
            Box(Modifier.fillMaxWidth().padding(vertical = Space.Section), Alignment.Center) { picture() }
        }
        StepTitle(title, line, centered)
        content()
    }
}

/**
 * A [StepPage] that asks one thing: [button] at its foot, on once [enabled], goes on by [onNext], as Skip does if
 * [skippable]. [instead] is another way on, over the button. No tap counts until a double tap that led here is over.
 */
@Composable
fun QuestionPage(
    title: String,
    line: String?,
    picture: (@Composable () -> Unit)?,
    progress: Progress?,
    onBack: (() -> Unit)?,
    onNext: () -> Unit,
    button: StringResource? = Res.string.setup_continue,
    enabled: Boolean = true,
    skippable: Boolean = false,
    centered: Boolean = false,
    instead: Pair<StringResource, () -> Unit>? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pastDoubleTap = rememberPastDoubleTap()
    val next = pastDoubleTap(onNext)
    StepPage(
        title,
        line,
        onBack?.let(pastDoubleTap),
        bottom =
            button?.let { onward ->
                {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        instead?.let { (label, tap) -> QuietButton(stringResource(label), pastDoubleTap(tap)) }
                        MainButton(stringResource(onward), next, enabled = enabled)
                    }
                }
            },
        picture = picture,
        progress = progress,
        onSkip = next.takeIf { skippable },
        centered = centered,
        content = content,
    )
}

/** The top of a step's page: Back, the bar and Skip, each where there is one. */
@Composable
internal fun StepHeader(
    onBack: (() -> Unit)?,
    progress: Progress?,
    onSkip: (() -> Unit)?,
) = HeaderRow(onBack) {
    Box(Modifier.weight(1f)) { if (progress != null) StepBar(progress) }
    if (onSkip == null) {
        Spacer(Modifier.width(Sizes.Touch))
    } else {
        CapFontScale(SHARED_ROW_FONT_SCALE) { QuietButton(stringResource(Res.string.skip), onSkip) }
    }
}

/** A step's large [title] and the [line] under it, said by a screen reader as the page comes. */
@Composable
fun StepTitle(
    title: String,
    line: String?,
    centered: Boolean = false,
) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    val align = if (centered) TextAlign.Center else TextAlign.Start
    Column(
        // A pane, so a screen reader says the title when the page comes or changes.
        Modifier
            .fillMaxWidth()
            .semantics { paneTitle = title }
            .padding(horizontal = Space.Tight)
            .padding(bottom = Space.Large),
        Arrangement.spacedBy(Space.Small),
    ) {
        WholeWords(title, type.headlineMedium, color(p.text), Modifier.fillMaxWidth().semantics { heading() }, align)
        if (line != null) TermText(line, type.bodyLarge, color(p.textMuted), Modifier.fillMaxWidth(), align)
    }
}

/** The bar at the top of a step's page. Material's own bar is one piece, so each part is one of them, full or empty. */
@Composable
private fun StepBar(progress: Progress) {
    val p = LocalPalette.current
    val place = stringResource(Res.string.step_of, progress.at.toString(), progress.of.toString())
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = place },
        Arrangement.spacedBy(Space.Small),
    ) {
        repeat(progress.of) { part ->
            LinearProgressIndicator(
                { if (part < progress.at) 1f else 0f },
                // Outlined, as the empty parts alone hardly show on the page.
                Modifier.weight(1f).height(Sizes.ProgressBar).border(Sizes.Line, color(p.onPicture), CircleShape),
                color(p.onPicture),
                color(p.picture),
                drawStopIndicator = {},
            )
        }
    }
}

/** The app's soft shapes, of a step's picture and the round button: Material's own, by how many lobes they have. */
enum class SoftOutline(
    val polygon: RoundedPolygon,
) {
    FOUR(MaterialShapes.Cookie4Sided),
    NINE(MaterialShapes.Cookie9Sided),
    TWELVE(MaterialShapes.Cookie12Sided),
}

/** A soft shape at the top of a step's page, with [content] in its middle. */
@Composable
fun SoftShape(
    outline: SoftOutline,
    content: @Composable () -> Unit,
) = Box(
    Modifier.size(Sizes.Picture).sunken(outline.polygon.toShape(), LocalPalette.current.picture),
    contentAlignment = Alignment.Center,
) { content() }

/** [SoftShape] around a large [icon]. */
@Composable
fun PictureIcon(
    outline: SoftOutline,
    icon: LineIcon,
) = SoftShape(outline) { LineIconView(icon, color(LocalPalette.current.onPicture), size = Sizes.PictureIcon) }
