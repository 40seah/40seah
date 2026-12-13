package app.fortyseah.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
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

    /** Between sections, and a sheet's side margin. */
    val Section = 24.dp

    /** At the foot of a scrolling page, so the last card does not sit on the edge. */
    val End = 32.dp
}

/** Corner rounding, from the smallest to the largest surface. */
object Corner {
    /** An icon's tile, a chip. */
    val Small = 10.dp

    /** A section's card of rows. */
    val Card = 18.dp

    /** The top of a sheet. */
    val Sheet = 24.dp
}

/** Fixed sizes of the shared pieces. */
object Sizes {
    /** The least height or width anything tappable has. */
    val Touch = 48.dp

    /** The least height of a row in a list. */
    val Row = 56.dp

    /** A line icon. */
    val Icon = 20.dp

    /** The tile an icon sits on at the start of a row. */
    val IconTile = 36.dp

    /** The most a row's value at its end takes, so the title keeps most of the width. */
    val RowValue = 150.dp

    /** A hairline between rows, or around a card. */
    val Line = 1.dp
}

/**
 * What a screen is drawn on. A card of rows takes the other of the two light colors, so it stands off the page
 * whether the page is the app's cream or a white sheet.
 */
enum class Ground { PAGE, SHEET }

val LocalGround = staticCompositionLocalOf { Ground.PAGE }
