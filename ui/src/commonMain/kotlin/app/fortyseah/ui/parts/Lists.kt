package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.ui.model.Palette
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.Ground
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalGround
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
        if (title != null) SectionTitle(title)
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

/** The card's color, the light color that is not the ground it sits on. */
@Composable
internal fun cardFill(p: Palette): Int = if (LocalGround.current == Ground.SHEET) p.background else p.surface

/** The other light color, for small tiles inside a card. */
@Composable
internal fun tileFill(p: Palette): Int = if (LocalGround.current == Ground.SHEET) p.surface else p.background

/** The rounded card: lays its children out in a column and draws a hairline between each two. */
@Composable
private fun RowsCard(content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(Corner.Card)
    val line = color(p.surfaceMuted)
    var gaps by remember { mutableStateOf(emptyList<Int>()) }
    Layout(
        content,
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color(cardFill(p)))
            .border(Sizes.Line, line, shape)
            .drawBehind {
                val inset = Space.Large.toPx()
                gaps.forEach { y ->
                    drawLine(
                        line,
                        Offset(inset, y.toFloat()),
                        Offset(size.width - inset, y.toFloat()),
                        Sizes.Line.toPx(),
                    )
                }
            },
    ) { measurables, constraints ->
        val rows = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val hair = Sizes.Line.roundToPx()
        val height = rows.sumOf { it.height } + hair * (rows.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            var y = 0
            val lines = mutableListOf<Int>()
            rows.forEachIndexed { i, row ->
                if (i > 0) {
                    lines += y
                    y += hair
                }
                row.place(0, y)
                y += row.height
            }
            if (lines != gaps) gaps = lines
        }
    }
}

/**
 * A row in a section: an optional [icon] on its tile, the [title] with an optional [detail] line under it, and at
 * the end either [value] with a chevron (when [onClick] opens something) or [trailing] (a switch, a button).
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: LineIcon? = null,
    detail: String? = null,
    value: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val tap =
        if (onClick !=
            null
        ) {
            Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        } else {
            Modifier
        }
    RowFrame(modifier.then(tap), icon, title, detail, enabled) {
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge,
                color = color(p.textMuted),
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = Sizes.RowValue),
            )
        }
        when {
            trailing != null -> trailing()
            onClick != null -> LineIconView(LineIcon.FORWARD, color(p.textMuted), size = Sizes.Icon)
        }
    }
}

/**
 * The frame every row shares: its height, padding, icon tile and text. [modifier] carries what tapping it does,
 * as a button, switch or radio button; [end] fills the space after the text.
 */
@Composable
fun RowFrame(
    modifier: Modifier,
    icon: LineIcon?,
    title: String,
    detail: String?,
    enabled: Boolean = true,
    end: @Composable RowScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.Row)
            .padding(horizontal = Space.Large, vertical = Space.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        if (icon != null) {
            Box(
                Modifier.size(Sizes.IconTile).clip(RoundedCornerShape(Corner.Small)).background(color(tileFill(p))),
                contentAlignment = Alignment.Center,
            ) { LineIconView(icon, color(if (enabled) p.text else p.textDisabled)) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Tight / 2)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = color(if (enabled) p.text else p.textDisabled),
            )
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = color(p.textMuted))
            }
        }
        end()
    }
}

/** The title at the top of a tab's page. */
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
