package app.fortyseah.design.parts

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.center
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.hide
import app.fortyseah.design.res.show
import app.fortyseah.design.res.value_passed
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.WholeWords
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.sizesDownFrom
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil

// The one list style (design canvas, "Settings · less flat", option B): every list is built from these.

/** A section: [title] (if any) over a card holding [content]'s rows, one under the other with a hairline between. */
@Composable
fun Section(
    title: String?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) SectionTitle(title) else Spacer(Modifier.height(Space.Section))
        RowsCard(content)
    }
}

/** A section's heading, lined up with the text of the rows under it. */
@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = color(LocalPalette.current.textMuted),
        modifier =
            Modifier
                .padding(start = Space.Large, end = Space.Large, top = Space.Section, bottom = Space.Small)
                .semantics { heading() },
    )
}

/** The rounded card of a [Section], without a heading: its children in a column with a hairline between each two. */
@Composable
fun RowsCard(content: @Composable () -> Unit) {
    val line = color(LocalPalette.current.surfaceMuted)
    // Where the hairlines go, found while placing the rows and read only when drawing.
    var lines by remember { mutableStateOf(emptyList<Float>()) }
    Layout(
        content,
        Modifier
            .fillMaxWidth()
            .raised()
            .drawBehind {
                val inset = Space.Large.toPx()
                lines.forEach { y ->
                    drawLine(line, Offset(inset, y), Offset(size.width - inset, y), Sizes.Line.toPx())
                }
            },
        RowsPolicy { if (it != lines) lines = it },
    )
}

/** Rows one under another, a hairline's height apart; rows that draw nothing take no hairline. */
private class RowsPolicy(
    val onLines: (List<Float>) -> Unit,
) : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val rows = measurables.map { it.measure(constraints.copy(minHeight = 0)) }.filter { it.height > 0 }
        val hair = Sizes.Line.roundToPx()
        val width =
            if (constraints.hasBoundedWidth) {
                constraints.maxWidth
            } else {
                rows.maxOfOrNull { it.width }
                    ?: constraints.minWidth
            }
        val height = rows.sumOf { it.height } + hair * (rows.size - 1).coerceAtLeast(0)
        return layout(width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var y = 0
            val lines = mutableListOf<Float>()
            rows.forEachIndexed { i, row ->
                if (i > 0) {
                    lines += y + hair / 2f
                    y += hair
                }
                row.placeRelative(0, y)
                y += row.height
            }
            onLines(lines)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ) = stacked(measurables) { it.minIntrinsicHeight(width) }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ) = stacked(measurables) { it.maxIntrinsicHeight(width) }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ) = measurables.maxOfOrNull { it.minIntrinsicWidth(height) } ?: 0

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ) = measurables.maxOfOrNull { it.maxIntrinsicWidth(height) } ?: 0

    private fun IntrinsicMeasureScope.stacked(
        measurables: List<IntrinsicMeasurable>,
        height: (IntrinsicMeasurable) -> Int,
    ): Int {
        val heights = measurables.map(height).filter { it > 0 }
        return heights.sum() + Sizes.Line.roundToPx() * (heights.size - 1).coerceAtLeast(0)
    }
}

/**
 * [value] sits beside the title if both fit on one line, or with [valueAtEnd] wraps the title, else under it. A [mark],
 * [isBold] or [isFramed] picks the row out, [isOver] strikes the value through, and [onClick] shows a chevron if it [opens].
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: LineIcon? = null,
    detail: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    opens: Boolean = true,
    strong: Boolean = false,
    mark: String? = null,
    isOver: Boolean = false,
    isBold: Boolean = false,
    isFramed: Boolean = false,
    valueAtEnd: Boolean = false,
    end: @Composable RowScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    val valueText: (@Composable () -> Unit)? = value?.let { { RowValue(it, strong, mark, isOver) } }
    val tint = if (mark == null) Modifier else Modifier.background(color(p.picture))
    val frame =
        if (isFramed) {
            Modifier.border(Sizes.Outline, color(p.accent), RoundedCornerShape(Corner.Card))
        } else {
            Modifier
        }
    RowFrame(
        title,
        tint.then(frame).then(modifier).press(onClick, showcased = title),
        icon,
        detail,
        trailing = valueText,
        isBold = isBold,
        titleWraps = valueAtEnd,
    ) {
        if (onClick != null && opens) LineIconView(LineIcon.FORWARD, color(p.textMuted))
        end()
    }
}

/**
 * A few words that stand out on a [ground] of their own, and are no button; [isLarge] beside a large text. An [icon]
 * has words of its own.
 */
@Composable
fun Pill(
    text: String,
    ground: Color,
    ink: Color,
    icon: Pair<LineIcon, String>? = null,
    isLarge: Boolean = false,
) {
    val type = MaterialTheme.typography
    Row(
        Modifier
            .background(ground, CircleShape)
            .padding(horizontal = if (isLarge) Space.Medium else Space.Small)
            .then(if (isLarge) Modifier.padding(vertical = Space.Tight) else Modifier),
        Arrangement.spacedBy(Space.Tight),
        Alignment.CenterVertically,
    ) {
        icon?.let { (sign, words) ->
            LineIconView(sign, ink, Modifier.semantics { contentDescription = words }, Sizes.InlineIcon)
        }
        OneLine(text, if (isLarge) type.labelMedium else type.labelSmall, ink)
    }
}

/** A row's value, muted or [strong], struck through once it [isOver], over its [mark] if it has one. */
@Composable
private fun RowValue(
    text: String,
    strong: Boolean,
    mark: String? = null,
    isOver: Boolean = false,
) {
    val p = LocalPalette.current
    var onTheLeft by remember { mutableStateOf(false) }
    // The two line up on the side of the row they are on: at its end beside the title, at its start under it.
    val side =
        Alignment.Horizontal { size, space, direction ->
            (if (onTheLeft) AbsoluteAlignment.Left else AbsoluteAlignment.Right).align(size, space, direction)
        }
    // With large text the value grows more slowly than the title, so the title stays the first thing read.
    CapFontScale(VALUE_MAX_SCALE, VALUE_GROWTH) {
        Column(
            Modifier.onPlaced {
                onTheLeft = it.boundsInParent().center.x <
                    it.parentCoordinates!!
                        .size.center.x
            },
            horizontalAlignment = side,
        ) {
            val passed = stringResource(Res.string.value_passed)
            Text(
                text,
                if (isOver) Modifier.semantics { stateDescription = passed } else Modifier,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (strong) FontWeight.SemiBold else null,
                color = color(if (strong) p.text else p.textMuted),
                textDecoration = if (isOver) TextDecoration.LineThrough else null,
            )
            if (mark != null) {
                Pill(mark, color(p.accent), color(p.onAccent))
            }
        }
    }
}

/**
 * A row folded at first, [label] at its end: a tap opens [more] in place under it, and another folds it. Screen
 * readers hear it as expandable. With no [more], a plain row.
 */
@Composable
fun FoldingRow(
    title: String,
    detail: String?,
    label: String,
    more: String,
) {
    if (more.isEmpty()) return RowFrame(title, detail = detail)
    val fold = rememberFold()
    Column(Modifier.folds(fold).press(fold.turn, label = label, showcased = null)) {
        // At the end, never under the title, and [more] under the whole row, so [label] keeps its place.
        RowFrame(title, detail = detail) {
            Box(Modifier.showcased(label, onTap = fold.turn)) { RowValue(label, strong = true) }
        }
        if (fold.isOpen) DetailText(more, Modifier.pageSides().padding(bottom = Space.Medium))
    }
}

/** What opens in place and folds again by a [turn]. */
internal class Fold(
    val isOpen: Boolean,
    val turn: () -> Unit,
)

/** Folded at first, and as it was left after a turn of the phone. */
@Composable
private fun rememberFold(): Fold {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    return Fold(isOpen) { isOpen = !isOpen }
}

/** Has a screen reader hear this as expandable, or to collapse while the [fold] is open. */
internal fun Modifier.folds(fold: Fold): Modifier {
    val act = {
        fold.turn()
        true
    }
    return semantics { if (fold.isOpen) collapse(action = act) else expand(action = act) }
}

/** [rows] folded at first under a row of their own in the same card, which says "Show" or "Hide" at its end. */
@Composable
fun FoldedRows(
    title: String,
    rows: @Composable () -> Unit,
) {
    val fold = rememberFold()
    val label = stringResource(if (fold.isOpen) Res.string.hide else Res.string.show)
    RowFrame(title, Modifier.folds(fold).press(fold.turn, label = label)) { RowValue(label, strong = true) }
    if (fold.isOpen) rows()
}

/** [rows] folded at first behind a wavy line, for what a list skips; a tap on the [title] in its middle opens them. */
@Composable
fun SkippedRows(
    title: String,
    rows: @Composable () -> Unit,
) {
    val fold = rememberFold()
    val p = LocalPalette.current
    val line = color(p.textDisabled)
    Box(
        Modifier
            .fillMaxWidth()
            .folds(fold)
            .press(fold.turn)
            .heightIn(min = Sizes.Touch)
            // Material's only wavy line is a progress bar, which a screen reader would announce as progress.
            .drawBehind { drawPath(waves(size.width, size.height / 2), line, style = Stroke(Sizes.Outline.toPx())) },
        Alignment.Center,
    ) {
        Text(
            title,
            Modifier.background(color(p.surface)).padding(horizontal = Space.Medium),
            style = MaterialTheme.typography.labelMedium,
            color = color(p.textMuted),
        )
    }
    if (fold.isOpen) rows()
}

/** A wavy line [width] long at the height [y]. */
private fun Density.waves(
    width: Float,
    y: Float,
) = Path().apply {
    val half = Sizes.Wave.width.toPx() / 2
    // A curve rises half as high as the point that pulls it.
    val pull = Sizes.Wave.height.toPx()
    moveTo(0f, y)
    repeat((width / half).toInt() + 1) { relativeQuadraticTo(half / 2, if (it % 2 == 0) -pull else pull, half, 0f) }
}

/** A row's detail: small muted text, its terms underlined, in the disabled ink when not [enabled]. */
@Composable
fun DetailText(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    TermText(text, MaterialTheme.typography.bodySmall, color(if (enabled) p.textMuted else p.textDisabled), modifier)
}

/** A row alone in its card that acts at once and opens nothing, such as a reset. */
@Composable
fun ActionRow(
    title: String,
    onClick: () -> Unit,
) = Section(null) { ListRow(title, onClick = onClick, opens = false) }

/**
 * [modifier] carries the tap. [trailing] sits beside the title if both fit on one line, or once it [titleWraps], else under
 * the text; [end] (a chevron, a switch) is always last. [start] stands where the [icon] would, such as a [NumberTile].
 */
@Composable
fun RowFrame(
    title: String,
    modifier: Modifier = Modifier,
    icon: LineIcon? = null,
    detail: String? = null,
    enabled: Boolean = true,
    start: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    isBold: Boolean = false,
    titleWraps: Boolean = false,
    end: @Composable RowScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    val style = MaterialTheme.typography.bodyLarge
    val ink = color(if (enabled) p.text else p.textDisabled)
    val lines =
        if (titleWraps) {
            val sizes = MaterialTheme.typography.sizesDownFrom(style.fontSize)
            ShrinksFirst(sizes.last().value / sizes.first().value)
        } else {
            OnOneLine
        }
    LineWithEnd(
        modifier.heightIn(min = Sizes.Row).rowSpace(),
        start = start ?: icon?.let { { RowTile { LineIconView(it, ink) } } },
        trailing = { trailing?.invoke() },
        end = end,
    ) {
        Column {
            WholeWords(
                title,
                if (isBold) style.copy(fontWeight = FontWeight.SemiBold) else style,
                ink,
                lines,
                TextAlign.Start,
            )
            if (detail != null) DetailText(detail, enabled = enabled)
        }
    }
}

/** The tile at a row's start that holds its icon or number. */
@Composable
private fun RowTile(content: @Composable () -> Unit) =
    Box(
        Modifier
            .size(Sizes.IconTile)
            .clip(RoundedCornerShape(Corner.Small))
            .background(color(LocalPalette.current.background)),
        contentAlignment = Alignment.Center,
    ) { content() }

/** A step's [number] in the tile an icon has on other rows, for a list to follow in order. */
@Composable
fun NumberTile(number: Int) =
    RowTile {
        // The tile does not grow with the phone's font size, as an icon's does not.
        CapFontScale(1f) {
            Text(
                number.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = color(LocalPalette.current.text),
            )
        }
    }

/**
 * [start], then [leading] with [trailing] beside or under it ([BesideOrUnder]), then [end], always last on the first
 * line: a row's frame, or Today's date line with its bell kept at the end.
 */
@Composable
fun LineWithEnd(
    modifier: Modifier = Modifier,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    start: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
    end: @Composable RowScope.() -> Unit = {},
    leading: @Composable () -> Unit,
) = Row(modifier, Arrangement.spacedBy(RowGap), verticalAlignment) {
    start?.invoke()
    BesideOrUnder(Modifier.weight(1f), trailing, leading)
    end()
}

/**
 * [leading], then [trailing] at the far end beside it when both fit and on a line under it otherwise: a row's title and
 * value, or Today's date and what sits across from it. Text in [leading] that is not [OnOneLine] wraps to make room.
 */
@Composable
fun BesideOrUnder(
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
    leading: @Composable () -> Unit,
) = FlowRow(
    modifier,
    horizontalArrangement = Arrangement.SpaceBetween,
    itemVerticalAlignment = Alignment.CenterVertically,
) {
    // The gap after it keeps the trailing part off it when they share a line.
    Box(Modifier.weight(1f).padding(end = RowGap)) { leading() }
    trailing()
}

/** Keeps a text in [BesideOrUnder] on one line, if it can be: what sits across from it goes under it sooner. */
val OnOneLine = Modifier.width(IntrinsicSize.Max)

/**
 * Has a [WholeWords] text in [BesideOrUnder] wrap and step down in size before what sits across from it goes under it:
 * its least width is its longest word's at the smallest size, a [share] of the one Compose reports, at its full size.
 */
private data class ShrinksFirst(
    val share: Float,
) : LayoutModifier {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val text = measurable.measure(constraints)
        return layout(text.width, text.height) { text.place(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurable: IntrinsicMeasurable,
        height: Int,
    ) = ceil(measurable.minIntrinsicWidth(height) * share).toInt()
}

/** A row's value grows at a third of the rate of the phone's text setting, to at most 1.3 times its normal size. */
private const val VALUE_GROWTH = 1f / 3

private const val VALUE_MAX_SCALE = 1.3f

/** The gap between the parts of a row. */
private val RowGap = Space.Medium

/** The title at the top of a tab's page, inset a little so it lines up with the page's margin over its cards. */
@Composable
fun PageTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = color(LocalPalette.current.text),
        modifier = modifier.padding(horizontal = Space.Tight, vertical = Space.Large).semantics { heading() },
    )
}

/** A page over the whole window: on the page's background, clear of the system bars, the camera and the keyboard. */
@Composable
fun Modifier.wholePage(): Modifier =
    fillMaxSize().background(color(LocalPalette.current.background)).safeDrawingPadding()

/** A page's margins: [pageSides], and room at the foot. */
fun Modifier.pagePadding(): Modifier = pageSides().padding(bottom = Space.End)

/** A page's side margins, a row's, for what sits above a scrolling page, such as the zmanim page's place. */
fun Modifier.pageSides(): Modifier = padding(horizontal = Space.Large)

/** A row's width and padding, shared by [RowFrame] and a row of headings such as [CheckGrid]'s. */
internal fun Modifier.rowSpace(): Modifier = fillMaxWidth().pageSides().padding(vertical = Space.Small)

/**
 * A full-width page that scrolls by [state], with [pagePadding]; a short one still takes [minHeight], margins and all.
 */
@Composable
fun Modifier.scrollingPage(
    minHeight: Dp = Dp.Unspecified,
    state: ScrollState = rememberScrollState(),
): Modifier = fillMaxWidth().verticalScroll(state).heightIn(min = minHeight).pagePadding()
