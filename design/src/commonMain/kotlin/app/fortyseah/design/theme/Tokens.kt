package app.fortyseah.design.theme

import androidx.compose.ui.unit.DpSize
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
}

/** Corner rounding, from the smallest to the largest surface. */
object Corner {
    /** An icon's tile. */
    val Small = 10.dp

    /** A chip: one line has round ends, and more lines are not cut at the corners. */
    val Chip = Sizes.Touch / 2

    /** A calendar key's swatch. */
    val Tiny = 4.dp

    /** A section's card of rows. */
    val Card = 18.dp

    /** The calendar's month sheet. */
    val Sheet = 20.dp

    /** The app icon's tile on Welcome, rounded about as a phone rounds the icon. */
    val AppMark = 22.dp

    /** A large tile; smaller ones have [Card]. */
    val Tile = 20.dp

    /** A page's banner. */
    val Banner = 28.dp
}

/** Fixed sizes of the shared pieces. */
object Sizes {
    /** The least height or width anything tappable has. */
    val Touch = 48.dp

    /** The least height of a row in a list. */
    val Row = 56.dp

    /** Today's round button. */
    val RoundButton = 280.dp

    /** The widest a QR code is drawn, its white margin included, or the camera's picture that one is read from. */
    val QrCode = 280.dp

    /** How wide Material's date picker always is; its own value is internal. */
    val DatePicker = 360.dp

    /** The shortest window with room for the clock a time is picked on; in a shorter one the time is typed. */
    val ClockWindow = 640.dp

    /** The shortest window with room for a day's headings at the largest text and a time under them. */
    val HeadingsWindow = 400.dp

    /** The small round button on the day card. */
    val SmallRoundButton = 72.dp

    /** A round button in a picture of Today, under Help. */
    val PictureRoundButton = 144.dp

    /** The status ring around a round button, and its gap from the button's edge. */
    val RingWidth = 8.dp
    val RingInset = 4.dp

    /** An icon beside a line of text, such as the chevron on a line that opens a day. */
    val InlineIcon = 16.dp

    /** The mark beside Today's status word. */
    val StatusMark = 28.dp

    /** A line icon. */
    val Icon = 20.dp

    /** A line icon on its own as a button, such as Back. */
    val ToolbarIcon = 24.dp

    /** The least height of a page's main button. */
    val Button = 56.dp

    /** The least width of a main button beside another; with less room they stand one under the other. */
    val HalfButton = 200.dp

    /** The least room, at the usual text size, for a page to pin a foot that may scroll, and still show its body. */
    val PinnedFootRoom = 280.dp

    /** The soft shape at the top of a step's page, and the icon in it. */
    val Picture = 172.dp
    val PictureIcon = 76.dp

    /** The widest a picture that plays the app's own screen is, as a large phone. */
    val Showcase = 400.dp

    /** The least height it takes on a short page, which then scrolls. */
    val ShowcaseFloor = 200.dp

    /** The least height of the pictures of the home screen widgets, so that their text can still be read. */
    val WidgetPicturesFloor = 400.dp

    /** The least height a screen that needs a phone's is laid out at in it: the smallest phone's, which has a month. */
    val ShowcasedScreen = 568.dp

    /** The finger in it. */
    val Finger = 32.dp

    /** How thick the bar is that shows which step this is. */
    val ProgressBar = 6.dp

    /** A small colored dot, such as the one on an entry type's chip. */
    val Dot = 10.dp

    /** The outline of a chip or card that can be chosen, chosen ones in their color, and of a pale calendar tint. */
    val Outline = 1.5.dp

    /** How far a sideways swipe goes before it moves to the next or previous day. */
    val SwipeToMove = 72.dp

    /** The tile an icon sits on at the start of a row. */
    val IconTile = 36.dp

    /** A hairline between rows, or around a card. */
    val Line = 1.dp

    /** The ring that marks today on the calendar. */
    val Mark = 2.dp

    /** A pull-down's strip of quick settings: how far the page comes down to show it. */
    val QuickStrip = 68.dp

    /** The bar on the sheet's top edge that opens the strip, and the strip of the edge it can be tapped in. */
    val Handle = DpSize(40.dp, 5.dp)
    val HandleArea = 24.dp

    /** How far each sheet under the month's shows below it. */
    val SheetEdge = 4.dp

    /** How far a day's tints stop short of its square's top and bottom, so the weeks read as rows. */
    val BandInset = 3.dp

    /** The icon beside a time in a day's square on the calendar. */
    val TimeIcon = 10.dp

    /** The gap between the lines of the hatch over a day on the calendar. */
    val Hatch = 6.dp

    /** The little ring in the corner of a day on the calendar. */
    val LittleRing = 7.dp

    /** The circle around a day number on the calendar at normal text; a short week has it smaller. */
    val DayMark = 36.dp

    /** A check grid's column, wide enough for a heading of two words such as "Before sunset". */
    val GridColumn = 88.dp

    /** A calendar key's swatch. */
    val Swatch = DpSize(18.dp, 12.dp)

    /** A banner's one height at normal text, whatever its card, and that of the picture at its foot. */
    val Banner = 268.dp
    val BannerPicture = 96.dp

    /** The dots at a banner's foot, one a card, the one of the card on show long. */
    val PageDot = DpSize(6.dp, 6.dp)
    val PageDotOnShow = DpSize(18.dp, 6.dp)

    /** How far a banner slides to hint that a card is on that side. */
    val Nudge = 18.dp

    /** The least height of a tile, two and three across. */
    val Tile = 96.dp
    val SmallTile = 80.dp

    /** The least width of each at normal text: with less room fewer stand side by side. */
    val TileWidth = 136.dp
    val SmallTileWidth = 88.dp

    /** The narrowest window whose list of tiles has room for a note between a name and a time. */
    val RoomForNote = 360.dp

    /** The round place a held tile is dropped on, and the finger's room at an edge that scrolls the page. */
    val DropTarget = 92.dp
    val ScrollEdge = 64.dp

    /** A bar of how much has passed, and how far a wavy line rises and how long each wave is. */
    val PassedBar = 8.dp
    val Wave = DpSize(20.dp, 6.dp)

    /** How soft the app's shadow is. */
    val ShadowBlur = 24.dp

    /** How far below a raised surface the shadow falls. */
    val ShadowDrop = 8.dp

    /** How far below a calendar tint its faint shadow falls. */
    val TintDrop = 2.dp

    /** The compass's dial, at the most, and how thick its arrow is. */
    val Dial = 300.dp
    val Needle = 5.dp

    /** The app icon's tile on Welcome. */
    val AppMark = 96.dp
}
