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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.design.model.Palette
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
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
    ;

    val shape: Shape get() = RoundedCornerShape(if (this == LARGE) Corner.Tile else Corner.Card)
}

/** How a tile stands out among the others. */
enum class TileTone {
    PLAIN,

    /** The one to look at. */
    LIFTED,

    /** Over: smaller too. */
    FADED,

    /** Something to act on. */
    CAUTION,
}

/** The ground of a tile, its outline and its text. */
private class TileColors(
    val ground: Int,
    val line: Int,
    val ink: Int,
    val quietInk: Int,
)

private fun Palette.tile(tone: TileTone): TileColors =
    when (tone) {
        TileTone.PLAIN -> TileColors(surface, surfaceMuted, text, textMuted)
        TileTone.LIFTED -> TileColors(surface, accent, text, textMuted)
        TileTone.FADED -> TileColors(background, border, textMuted, textMuted)
        TileTone.CAUTION -> TileColors(caution, cautionLine, onCaution, onCaution)
    }

/** What a [Tile] says. */
class TileText(
    val name: String,
    /** The one thing to read, such as a time; null where the note says it all. A long one goes under a wide tile's name. */
    val fact: String? = null,
    /** The quiet line, such as the time left. */
    val note: String? = null,
)

/** A tile's marks: what it is of, and what it is besides, each of [others] with what a screen reader says for it. */
class TileMarks(
    val icon: LineIcon,
    val others: List<Pair<LineIcon, String>>,
)

/**
 * One fact on a card of its own, of [size] or, where it [isWide], the page's width. Where it is not [isNamed] its icon
 * alone says what it is of. A [picture] goes under it.
 */
@Composable
fun Tile(
    text: TileText,
    marks: TileMarks,
    tone: TileTone,
    size: TileSize,
    isNamed: Boolean,
    isWide: Boolean,
    picture: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPalette.current.tile(tone)
    val isSmaller = tone == TileTone.FADED
    val type = MaterialTheme.typography
    val frame =
        modifier
            .background(color(colors.ground), size.shape)
            .border(Sizes.Outline, color(colors.line), size.shape)
            .padding(horizontal = if (size == TileSize.SMALL) Space.Small else Space.Medium, vertical = Space.Small)
    val alone = text.name.takeUnless { isNamed }
    if (size == TileSize.LIST || isWide) {
        val style = if (isSmaller) type.bodyLarge else type.titleMedium
        CapFontScale(SHARED_ROW_FONT_SCALE) {
            // On a narrow phone, or with larger text, the note goes from between the two to under the name.
            val room = LocalWindowInfo.current.containerDpSize.width
            val isUnder = isWide || room < Sizes.RoomForNote * LocalDensity.current.fontScale
            val fact = style.copy(fontWeight = FontWeight.SemiBold)
            val long = text.fact?.takeIf { isWide && it.length > LONG_FACT }
            Column(frame.fillMaxWidth(), Arrangement.spacedBy(Space.Small)) {
                Row(
                    Modifier.heightIn(min = Sizes.Icon * 2),
                    Arrangement.spacedBy(Space.Small),
                    Alignment.CenterVertically,
                ) {
                    TileIcon(marks.icon, colors, alone)
                    Column(Modifier.weight(1f)) {
                        if (isNamed) {
                            WholeWords(text.name, type.labelLarge, color(colors.ink), textAlign = TextAlign.Start)
                        }
                        long?.let { WholeWords(it, fact, color(colors.ink), textAlign = TextAlign.Start) }
                        if (isUnder) text.note?.let { Note(it, colors) }
                    }
                    if (!isUnder) text.note?.let { Note(it, colors, Modifier.weight(1f), TextAlign.End) }
                    when {
                        text.fact == null || long != null -> Unit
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
                if (hasRoom) TileIcon(marks.icon, colors, alone)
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

/** A small icon, [said] to a screen reader if it is; one that stands [alone] for a name is larger, and says it. */
@Composable
private fun TileIcon(
    icon: LineIcon,
    colors: TileColors,
    alone: String? = null,
    said: String? = alone,
) = LineIconView(
    icon,
    color(colors.quietInk),
    if (said == null) Modifier else Modifier.semantics { contentDescription = said },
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
) = marks.others.forEach { (icon, said) -> TileIcon(icon, colors, said = said) }

/**
 * [tiles] side by side, as many as [size] has where they fit, each named by [keyOf] and glided to its place when the
 * order changes; one that [isWide] takes a line. [tile] draws each with the modifier it is given, held by [drag].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun <T> TileGrid(
    tiles: List<T>,
    keyOf: (T) -> String,
    size: TileSize,
    isWide: (T) -> Boolean,
    drag: TileDrag,
    tile: @Composable (T, Modifier) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    // Of a width of their own: a flexible column of Compose's grid grows with the text of a tile that takes a line.
    val least = (if (size == TileSize.SMALL) Sizes.SmallTileWidth else Sizes.TileWidth) * LocalDensity.current.fontScale
    val columns = ((maxWidth + TileGap) / (least + TileGap)).toInt().coerceIn(1, size.across)
    val across = (maxWidth - TileGap * (columns - 1)) / columns
    val gliding = motion(MaterialTheme.motionScheme.slowSpatialSpec<Rect>())
    SideEffect { drag.order = tiles.map(keyOf) }
    LookaheadScope {
        Grid(
            {
                repeat(columns) { column(across) }
                gap(TileGap)
            },
            Modifier.onPlaced {
                drag.grid = it
                drag.gridAhead = it.toLookaheadCoordinates()
            },
        ) {
            tiles.forEach {
                key(keyOf(it)) {
                    tile(
                        it,
                        Modifier
                            .gridItem(columnSpan = if (isWide(it)) columns else 1)
                            .onPlaced { place -> drag.places[keyOf(it)] = place.toLookaheadCoordinates() }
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

/** The longest fact, in letters, that is beside the name of a wide tile; a longer one has the lines under it. */
private const val LONG_FACT = 30
