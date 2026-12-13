package app.fortyseah.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * The app's distances: every gap, margin and padding on screen is one of these, so screens stay in step. Screens
 * never write a number of dp of their own (DesignRulesTest checks); a new distance is added here, once.
 */
object Space {
    /** Between a line of text and the line under it that belongs to it. */
    val Tight = 4.dp

    /** Between small things in a row, and above and below a row's text. */
    val Small = 8.dp

    /** Between an icon and its text, and inside a row. */
    val Medium = 12.dp

    /** A row's side padding, and the gap between a page's edge and its cards. */
    val Large = 16.dp

    /** A page's side margin for text that is not in a card. */
    val Page = 20.dp

    /** Between sections. */
    val Section = 24.dp

    /** At the foot of a scrolling page, so the last card does not sit on the edge. */
    val End = 32.dp

    /** How far down an empty list's one line sits, about a third of the way down a phone. */
    val EmptyList = 160.dp
}

/** Corner rounding, from the smallest to the largest surface. */
object Corner {
    /** An icon's tile, a chip. */
    val Small = 10.dp

    /** A section's card of rows. */
    val Card = 18.dp
}

/** A shape with fully rounded ends: chips, and buttons of one line. */
val PillShape = RoundedCornerShape(percent = 50)

/** Fixed sizes of the shared pieces. */
object Sizes {
    /** The least height or width anything tappable has. */
    val Touch = 48.dp

    /** The least height of a row in a list. */
    val Row = 56.dp

    /** Today's round button. */
    val RoundButton = 280.dp

    /** The small round button on the day card. */
    val SmallRoundButton = 72.dp

    /** The status ring around a round button, and its gap from the button's edge. */
    val RingWidth = 8.dp
    val RingInset = 4.dp

    /** A line icon. */
    val Icon = 20.dp

    /** A line icon on its own as a button, such as Back. */
    val ToolbarIcon = 24.dp

    /** The height of a page's main button: a card's, and the entry screen's Submit. */
    val Button = 56.dp

    /** A small colored dot, such as the one on an entry type's chip. */
    val Dot = 10.dp

    /** The outline of a chip or card that can be chosen; chosen ones take their color. */
    val Outline = 1.5.dp

    /** How far a sideways swipe goes before it moves to the next or previous day or item. */
    val SwipeToMove = 72.dp

    /** How far a row is dragged sideways before letting go answers it. */
    val SwipeToAnswer = 96.dp

    /** The tile an icon sits on at the start of a row. */
    val IconTile = 36.dp

    /** The most a row's value at its end takes, so the title keeps most of the width. */
    val RowValue = 150.dp

    /** A hairline between rows, or around a card. */
    val Line = 1.dp
}
