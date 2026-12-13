package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutIdParentData
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import app.fortyseah.ui.theme.CapFontScale
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color

/*
 * The one list style of the app (design canvas, "Settings · less flat", option B): a section is a small heading
 * over a rounded card of rows, with a hairline between rows. Settings, the setting cards, the day card and every
 * other list are built from these, so they cannot drift apart.
 */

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
    val p = LocalPalette.current
    val shape = RoundedCornerShape(Corner.Card)
    val line = color(p.surfaceMuted)
    // Where the hairlines go, found while placing the rows and read only when drawing.
    var lines by remember { mutableStateOf(emptyList<Float>()) }
    Layout(
        content,
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color(p.surface))
            .border(Sizes.Line, line, shape)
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
 * A row in a section: an optional [icon] on its tile, the [title] with an optional [detail] line under it, and
 * [value] and, when [onClick] opens something ([opens]), a chevron; a row that acts at once has none. The value sits
 * at the end when it and the title each fit on one line, and under the title otherwise, so no word is broken. A row
 * with a switch or a radio button is built on [RowFrame] instead, so the whole row is the one control. A [strong]
 * value stands out in full ink, such as the next time to come.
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
) {
    val p = LocalPalette.current
    val tap = onClick?.let { Modifier.clickable(role = Role.Button, onClick = it) } ?: Modifier
    val valueText: (@Composable () -> Unit)? =
        value?.let {
            {
                // With large text the value grows more slowly than the title, so the title stays the first thing read.
                CapFontScale(VALUE_MAX_SCALE, VALUE_GROWTH) {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (strong) FontWeight.SemiBold else null,
                        color = color(if (strong) p.text else p.textMuted),
                    )
                }
            }
        }
    RowFrame(title, modifier.then(tap), icon, detail, trailing = valueText) {
        if (onClick != null && opens) LineIconView(LineIcon.FORWARD, color(p.textMuted))
    }
}

/**
 * The frame every row shares: its height, padding, icon tile and text. [modifier] carries what tapping it does,
 * as a button, switch or radio button. [trailing], a value or buttons, sits at the end when it and the title each
 * fit on one line, and under the text otherwise, so it never squeezes the title into broken words. [end] is always
 * at the end, after everything: a chevron, a switch.
 */
@Composable
fun RowFrame(
    title: String,
    modifier: Modifier = Modifier,
    icon: LineIcon? = null,
    detail: String? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    end: @Composable RowScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    val ink = color(if (enabled) p.text else p.textDisabled)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.Row)
            .padding(horizontal = Space.Large, vertical = Space.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        if (icon != null) {
            Box(
                Modifier.size(Sizes.IconTile).clip(RoundedCornerShape(Corner.Small)).background(color(p.background)),
                contentAlignment = Alignment.Center,
            ) { LineIconView(icon, ink) }
        }
        Layout(
            {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = ink)
                if (detail != null) {
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = color(if (enabled) p.textMuted else p.textDisabled),
                        modifier = Modifier.layoutId(DETAIL),
                    )
                }
                if (trailing != null) Box(Modifier.layoutId(TRAILING)) { trailing() }
            },
            Modifier.weight(1f),
            TextAndTrailing,
        )
        end()
    }
}

/** A row's value grows at a third of the rate of the phone's text setting, to at most 1.3 times its normal size. */
private const val VALUE_GROWTH = 1f / 3

private const val VALUE_MAX_SCALE = 1.3f

/** The gap between the parts of a row. */
private val RowGap = Space.Medium

private const val DETAIL = "detail"
private const val TRAILING = "trailing"

/**
 * The title, the detail line under it, and the trailing part: at the end, centred on the text, when the title and
 * the trailing part each fit on one line beside each other; otherwise under the text.
 */
private object TextAndTrailing : MeasurePolicy {
    /** The children by role, and whether the trailing part goes beside the text at [width]. */
    private class Parts<T : IntrinsicMeasurable>(
        children: List<T>,
        density: Density,
        width: Int,
    ) {
        val title = children.first()
        val detail = children.firstOrNull { it.id == DETAIL }
        val trailing = children.firstOrNull { it.id == TRAILING }
        val gap = with(density) { RowGap.roundToPx() }
        val trailingWidth = trailing?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        val beside = trailing != null && title.maxIntrinsicWidth(Constraints.Infinity) + gap + trailingWidth <= width

        // An unbounded width, as when a parent asks for a height at any width, stays unbounded.
        val textWidth = if (beside && width != Constraints.Infinity) width - gap - trailingWidth else width
        val texts = listOfNotNull(title, detail)

        private val IntrinsicMeasurable.id get() = (parentData as? LayoutIdParentData)?.layoutId

        /** The width the trailing part gets. */
        val endWidth = if (beside) trailingWidth else width

        /** The row's height from the text's height and the trailing part's, if any. */
        fun height(
            text: Int,
            end: Int?,
        ) = when {
            end == null -> text
            beside -> maxOf(text, end)
            else -> text + end
        }

        /** The height at the width, from each child's height at the width it gets. */
        fun height(childHeight: (IntrinsicMeasurable, Int) -> Int) =
            height(texts.sumOf { childHeight(it, textWidth) }, trailing?.let { childHeight(it, endWidth) })
    }

    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val width =
            if (constraints.hasBoundedWidth) {
                constraints.maxWidth
            } else {
                maxIntrinsicWidth(measurables, Constraints.Infinity).coerceAtLeast(constraints.minWidth)
            }
        val parts = Parts(measurables, this, width)
        val texts = parts.texts.map { it.measure(Constraints(maxWidth = parts.textWidth)) }
        val end = parts.trailing?.measure(Constraints(maxWidth = parts.endWidth))
        val textHeight = texts.sumOf { it.height }
        val height = parts.height(textHeight, end?.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        return layout(width, height) {
            var y = if (parts.beside) (height - textHeight) / 2 else 0
            texts.forEach {
                it.placeRelative(0, y)
                y += it.height
            }
            when {
                end == null -> Unit
                parts.beside -> end.placeRelative(width - end.width, (height - end.height) / 2)
                else -> end.placeRelative(0, y)
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ) = measurables.maxOfOrNull { it.minIntrinsicWidth(height) } ?: 0

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int {
        val parts = Parts(measurables, this, Constraints.Infinity)
        val line =
            parts.title.maxIntrinsicWidth(height) + (parts.trailing?.let { parts.gap + parts.trailingWidth } ?: 0)
        return maxOf(line, parts.detail?.maxIntrinsicWidth(height) ?: 0)
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ) = Parts(measurables, this, width).height { child, w -> child.minIntrinsicHeight(w) }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ) = Parts(measurables, this, width).height { child, w -> child.maxIntrinsicHeight(w) }
}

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
