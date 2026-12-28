package app.fortyseah.design.parts

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.SHARED_ROW_FONT_SCALE
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.WholeWords
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion

/** How large tiles are, by how many stand side by side on a phone. Phones store the [key]. */
enum class TileSize(
    val key: String,
    val across: Int,
) {
    LARGE("large", 2),
    SMALL("small", 3),
    LIST("list", 1),
}

/** The ground of a tile, its outline and its text. */
class TileColors(
    val ground: Int,
    val line: Int,
    val ink: Int,
    val quietInk: Int = ink,
)

/** What a [Tile] says. */
class TileText(
    val name: String,
    /** The one thing to read, such as a time; null where the note says it all. */
    val fact: String? = null,
    /** The quiet line, such as the time left. */
    val note: String? = null,
)

/** A tile's marks: what it is of, a warning, that it is of a coming day, and that it stays where he put it. */
class TileMarks(
    val icon: LineIcon?,
    val warns: Boolean = false,
    val isOfAnotherDay: Boolean = false,
    val isPinned: Boolean = false,
)

/**
 * One fact on a card of its own, of [size] or the page's width; [isSmaller] once it is over. Where it is not [isNamed] its
 * icon alone says what it is of. A [picture] goes under it.
 */
@Composable
fun Tile(
    text: TileText,
    marks: TileMarks,
    colors: TileColors,
    size: TileSize,
    modifier: Modifier = Modifier,
    isNamed: Boolean = true,
    isSmaller: Boolean = false,
    isWide: Boolean = false,
    picture: (@Composable () -> Unit)? = null,
) {
    val type = MaterialTheme.typography
    val shape = RoundedCornerShape(if (size == TileSize.LARGE) Corner.Tile else Corner.Card)
    val frame =
        modifier
            .clip(shape)
            .background(color(colors.ground))
            .border(Sizes.Outline, color(colors.line), shape)
            .padding(horizontal = if (size == TileSize.SMALL) Space.Small else Space.Medium, vertical = Space.Small)
    val alone = text.name.takeUnless { isNamed }
    if (size == TileSize.LIST || isWide) {
        val style = if (isSmaller) type.bodyLarge else type.titleMedium
        CapFontScale(SHARED_ROW_FONT_SCALE) {
            // On a narrow phone, or with larger text, the note goes from between the two to under the name.
            val room = LocalWindowInfo.current.containerDpSize.width
            val isUnder = isWide || room < Sizes.RoomForNote * LocalDensity.current.fontScale
            Column(frame.fillMaxWidth(), Arrangement.spacedBy(Space.Small)) {
                Row(
                    Modifier.heightIn(min = Sizes.Icon * 2),
                    Arrangement.spacedBy(Space.Small),
                    Alignment.CenterVertically,
                ) {
                    marks.icon?.let { TileIcon(it, colors, alone) }
                    Column(Modifier.weight(1f)) {
                        if (isNamed) {
                            WholeWords(text.name, type.labelLarge, color(colors.ink), textAlign = TextAlign.Start)
                        }
                        if (isUnder) text.note?.let { Note(it, colors) }
                    }
                    if (!isUnder) text.note?.let { Note(it, colors, Modifier.weight(1f), TextAlign.End) }
                    val fact = style.copy(fontWeight = FontWeight.SemiBold)
                    when {
                        text.fact == null -> Unit
                        isUnder -> WholeWords(text.fact, fact, color(colors.ink), Modifier.weight(1f), TextAlign.End)
                        else -> Text(text.fact, color = color(colors.ink), style = fact)
                    }
                    Marks(marks, colors)
                }
                picture?.invoke()
            }
        }
    } else {
        val large = size == TileSize.LARGE
        val style = if (large) type.headlineMedium else type.titleMedium
        Column(
            frame.fillMaxWidth().heightIn(min = if (large) Sizes.Tile else Sizes.SmallTile).fillMaxHeight(),
            Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.Tight),
            ) {
                // Where room is short the icon goes first, never the word.
                val hasRoom = large || !isNamed || text.name.length <= SHORT_WORD
                marks.icon?.takeIf { hasRoom }?.let { TileIcon(it, colors, alone) }
                Box(Modifier.weight(1f)) {
                    if (isNamed) {
                        WholeWords(text.name, type.labelMedium, color(colors.quietInk), textAlign = TextAlign.Start)
                    }
                }
                if (large) Marks(marks, colors)
            }
            text.fact?.let {
                val fact = if (isSmaller) type.titleSmall else style
                OneLine(it, fact.copy(fontWeight = FontWeight.SemiBold), color(colors.ink))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { text.note?.let { Note(it, colors) } }
                // Its name takes the whole of the narrow line.
                if (!large) Marks(marks, colors)
            }
        }
    }
}

/** A small icon; one that stands [alone] for a name is larger, and says it to a screen reader. */
@Composable
private fun TileIcon(
    icon: LineIcon,
    colors: TileColors,
    alone: String? = null,
) = LineIconView(
    icon,
    color(colors.quietInk),
    if (alone == null) Modifier else Modifier.semantics { contentDescription = alone },
    if (alone == null) Sizes.InlineIcon else Sizes.Icon,
)

@Composable
private fun Note(
    text: String,
    colors: TileColors,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
) = WholeWords(text, MaterialTheme.typography.labelSmall, color(colors.quietInk), modifier, align)

@Composable
private fun Marks(
    marks: TileMarks,
    colors: TileColors,
) {
    if (marks.isOfAnotherDay) TileIcon(LineIcon.COMING_DAY, colors)
    if (marks.isPinned) TileIcon(LineIcon.TACK, colors)
    if (marks.warns) TileIcon(LineIcon.WARNING, colors)
}

/**
 * [tiles] side by side, as many as [size] has where they fit, each named by [keyOf] and glided to its place when the order
 * changes; one that [isWide] takes a line. [tile] draws each with the modifier it is given.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun <T> TileGrid(
    tiles: List<T>,
    keyOf: (T) -> String,
    size: TileSize,
    isWide: (T) -> Boolean,
    tile: @Composable (T, Modifier) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    // Of a width of their own: a flexible column of Compose's grid grows with the text of a tile that takes a line.
    val least = (if (size == TileSize.SMALL) Sizes.SmallTileWidth else Sizes.TileWidth) * LocalDensity.current.fontScale
    val columns = ((maxWidth + TileGap) / (least + TileGap)).toInt().coerceIn(1, size.across)
    val across = (maxWidth - TileGap * (columns - 1)) / columns
    val gliding = motion(MaterialTheme.motionScheme.slowSpatialSpec<Rect>())
    LookaheadScope {
        Grid({
            repeat(columns) { column(across) }
            gap(TileGap)
        }) {
            tiles.forEach {
                key(keyOf(it)) {
                    tile(
                        it,
                        Modifier
                            .gridItem(columnSpan = if (isWide(it)) columns else 1)
                            .animateBounds(this@LookaheadScope, boundsTransform = { _, _ -> gliding }),
                    )
                }
            }
        }
    }
}

private val TileGap = Space.Medium

/** The longest name, in letters, that leaves room for the icon on a small tile. */
private const val SHORT_WORD = 8
