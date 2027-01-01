# Shared helpers

**Read this before you write any code.** It lists every shared helper of both apps: the design pieces screens are
built from, the text formatters, the model's shared definitions, and the test fixtures. Before you write a row, a
button, a dialog, a formatter, a conversion, a `when` over an enum or a test fixture, find the helper here that
already does it and use it. If none fits, look for a near one to extend before you write a new one.

These are the project's hard rules (see [AGENTS.md](../AGENTS.md)): no boilerplate, always DRY,
built-ins first and KosherKotlin first. This list holds only what the Kotlin standard library, Compose and Material,
the platform and the app's libraries do not already do; check those before adding a helper here.

**Keeping this list current is part of every change.** A pull request that adds, renames or removes a shared helper
updates this file in the same pull request. `HelpersDocTest` checks it:

- A heading names a file, from the repository root. Each bullet names its helpers in backticks before its colon.
- Under a full heading, every declaration of the file that is not private must be named, and so must the members
  of its objects (such as each value of `Space`).
- A heading marked _(selected)_ lists only the shared helpers of a larger file. Each name must still be declared in
  that file.
- Every file in a `parts`, `theme` or `text` folder of a module with screens (`design`, `calendar-ui`, `zmanim-ui`,
  `diagnostics`, `shell`, `ui`, `luach-ui`) must have a full heading here.

The shared modules (docs/rules/shared-modules.md) hold what 40seah and the zmanim app both use, with no niddah rule or
text in them (`SharedModulesTest`). Each one's packages begin with its name. Put a new
helper in the lowest module that can hold it. A helper in `engine`, `data` or `ui` is 40seah's alone, and one in
`luach-ui` the zmanim app's.

## Design pieces

Screens are built only from these. A screen never writes its own number of dp or sp, its own divider or its own
card, and never builds its own tap, button, switch, dialog, sheet, bar or animation (`DesignRulesTest`).
A value or piece that is missing is added here, once.

### `design/src/commonMain/kotlin/app/fortyseah/design/theme/Tokens.kt`

- `Space`: every gap, margin and padding.
  - `Tight` (4), `Small` (8), `Medium` (12): within and between small things.
  - `Large` (16): a row's side padding.
  - `Page` (20): a page's margin.
  - `Section` (24): between sections.
  - `End` (32): the foot of a scrolling page.
- `Corner`: rounding.
  - `Tiny`, `Small`: a key's swatch; icon tiles.
  - `Chip`: a chip of one line or more.
  - `Card`, `Sheet`: a section's card; the calendar's month sheet.
  - `AppMark`: the app icon's tile on Welcome.
  - `Tile`, `Banner`: a large tile, and the zmanim app's banner.
- `Sizes`: fixed sizes of the shared pieces.
  - `Touch`, `Row`, `Button`: the least tappable size, a row, a main button.
  - `HalfButton`: the least width of a main button beside another, or else they stand one under the other.
  - `PinnedFootRoom`: the least room for a page to pin a foot that may scroll, such as the entry screen's.
  - `Icon`, `ToolbarIcon`, `InlineIcon`, `IconTile`: icons in rows, toolbars and the tab bar, beside a line of text,
    and the tile behind a row's icon.
  - `RoundButton`, `SmallRoundButton`, `PictureRoundButton`, `RingWidth`, `RingInset`, `StatusMark`: the round
    buttons, the one in a picture under Help, their ring, and Today's check.
  - `Picture`, `PictureIcon`, `ProgressBar`: a step's soft shape, the icon in it, and the bar over it.
  - `Dial`, `Needle`: the widest the compass is drawn, and how thick its arrow is.
  - `QrCode`: the widest a QR code is drawn, with its margin, or the camera's picture that one is read from.
  - `DatePicker`: how wide Material's date picker always is, so a narrower window draws it smaller.
  - `ClockWindow`: the shortest window with room for the clock `TimeDialog` shows.
  - `HeadingsWindow`: the shortest window with room for the zmanim page's headings at the largest text.
  - `Showcase`, `ShowcaseFloor`, `ShowcasedScreen`, `Finger`: the widest and the lowest a picture that plays the app's
    own screen is, the least height a `phoneTall` one is laid out at, and the finger in it.
  - `WidgetPicturesFloor`: the least height of the tour's pictures of the home screen widgets.
  - `TimeIcon`: the icon beside a time in a day's square on the calendar.
  - `Dot`, `Outline`, `Line`, `Mark`: a chip's dot, an outline, a hairline, today's ring on the calendar.
  - `SwipeToMove`: how far a swipe goes before it moves to the next or previous day.
  - `GridColumn`: a check grid's column, room for a heading of two words.
  - `ShadowBlur`, `ShadowDrop`: how soft the app's one shadow is, and how far below a raised surface it falls.
  - `TintDrop`: how far below a calendar tint its faint shadow falls.
  - `QuickStrip`, `Handle`, `HandleArea`, `SheetEdge`, `DayMark`, `BandInset`, `Hatch`, `Swatch`: the
    pull-down strip, its handle, and the calendar's stacked sheets, day squares and key.
  - `LittleRing`: the ring in the corner of a day whose bedikah was not clean.
  - `AppMark`: the app icon's tile on Welcome.
  - `Banner`, `BannerPicture`, `PageDot`, `PageDotOnShow`, `Nudge`: the banner, a picture on one of its cards, the dots
    of its cards, and how far they slide to show that there are more.
  - `Tile`, `SmallTile`, `TileWidth`, `SmallTileWidth`, `RoomForNote`: the least height and width of a tile, and the
    window in which a line of the list has room for its note.
  - `DropTarget`, `ScrollEdge`: a place to drop a held tile on, and how near an edge it scrolls the page.
  - `PassedBar`, `Wave`: the bar of how much of a time has passed, and one wave of `SkippedRows`.

For fully rounded ends, as on chips and one-line buttons, use Compose's own `CircleShape`.

### `design/src/commonMain/kotlin/app/fortyseah/design/theme/Theme.kt`

- `FortySeahTheme`: the app's theme, light or dark, in the colors of its `palette`: 40seah's, or those another app passes.
- `LocalPalette`: the palette in use.
- `color`: turns a palette value (0xRRGGBB) into a Compose color.
- `CapFontScale`: caps the phone's font-size setting, for the few fixed-width layouts such as the calendar's seven
  columns and for headings in a short window, and can slow its growth, so secondary text such as a row's value stays
  smaller than its title.
- `SHARED_ROW_FONT_SCALE`: that cap for a word sharing a phone's width: a tab's name, Skip beside the bar of steps, or
  the date picker's days.
- `layoutIsRtl`: whether the screen is laid out right to left. Use it, never `LocalLayoutDirection` by hand.
- `BannerNumerals`, `numeralSizes`: the style of the one time on a banner's card, and the sizes it steps down through.
- `SmallMark`: "AM" or "PM" beside a large time, as a share of its size.

Text sizes come from the theme's `MaterialTheme.typography`; `displaySmall` is the Today status word's alone. Never
set a font size, or an opacity on text: muted text uses the palette's `textMuted` or `textDisabled`.

### `design/src/commonMain/kotlin/app/fortyseah/design/theme/LineIcon.kt`

- `LineIcon`: every icon in the app, drawn on one 24-unit grid with one stroke. This includes the tab icons
  (`TODAY`, `CALENDAR`, `CLOCK`, `SETTINGS`), `CHECK`, `OPEN` (a bedikah not yet checked off), `QUESTION`, `WARNING`,
  `FORWARD`/`BACK` (mirrored in Hebrew and Yiddish) and `CLOSE`, and the holidays' pictures. Add an icon here, never a
  `Canvas` of your own.
- `LineIconView`: shows a `LineIcon` in a tint, at `Sizes.Icon` unless a size is given.
- `drawLineIcon`: a `LineIcon` over a whole drawing, for a picture that no screen shows, such as a widget's.

### `design/src/commonMain/kotlin/app/fortyseah/design/theme/HolidayPicture.kt`

- `holidayPicture`: the picture of a `CalendarDay`'s holiday, by KosherKotlin's own number for it. Never a list of
  holidays of your own.

### `design/src/commonMain/kotlin/app/fortyseah/design/theme/FitText.kt`

- `OneLine`: text on one line that steps down through the theme's sizes until it fits, such as a month's name;
  past the smallest it wraps.
- `WholeWords`: text that may wrap between words, or after a dash, but never inside a word, stepping down to fit, such as
  the round button's label or a row's title. Centered unless told otherwise.
- `Fit`, `breaksInsideAWord`, `sizesDownFrom`, `firstFitting`: the fitting rules both of these use, internal for
  `FitTextTest`. Screens never call them; `breaksInsideAWord` is public for screen tests that check a line's breaks.
- `TextStyle.lineRoom`: how high a line of a style is at a density's font size, for a layout that keeps room for one.

### `design/src/commonMain/kotlin/app/fortyseah/design/theme/Gestures.kt`

- `Modifier.swipeToMove`: a sideways swipe to the next or previous day, the right way round in either reading
  direction.

### `design/src/commonMain/kotlin/app/fortyseah/design/theme/Motion.kt`

- `LocalReduceMotion`: whether animations are off on the phone.
- `motion`: an animation spec that jumps straight to its end when animations are off. Pass a spec through it
  whenever you give one, taking it from `MaterialTheme.motionScheme` where one fits.
- `movingSpec`: how a page, a banner's card or the pull-down's strip comes to rest where a tap sends it or a finger lets it
  go.
- `underFinger`: the spec for what a held gesture moves, step for step with the finger, such as a page swiped away.
- `playing`: the even clock of a drawing that plays through once and times its own parts, such as the confetti or the
  sun's way over the zmanim app's banner.
- `fadingColor`: a color that fades to its new value as a status changes, at once when animations are off.
- `Modifier.pulsing`: swells what needs a look a few times once it is on, such as a banner's new name or the compass's
  degrees; not at all when animations are off.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Lists.kt`

- `Section`: a titled card of rows. With no title, the card alone after a section's gap.
- `SectionTitle`: a section's heading on its own.
- `RowsCard`: the rounded card of rows with hairlines between them, without a heading.
- `ListRow`: the row. It has an optional icon tile, a title with an optional detail line, an optional value, and a
  chevron when it opens something. The value goes under a title it does not fit beside on one line; `valueAtEnd` wraps
  the title beside it instead, as the zmanim app's times all do. `strong` puts the value in full ink, such as the next
  time to come, a `mark` under it tints the row, as the zmanim app's next zman, `isOver` strikes it through and has a
  screen reader say that it passed, `isFramed` puts a line round it, and `end` stands last.
- `SkippedRows`: a wavy line in place of rows left out of a list, which a tap folds open.
- `FoldingRow`: a row folded at first, with a word at its end such as "Why"; a tap opens more text in place under
  the row, read aloud as expandable, such as an onah's reasons on the day card. With no more text, a plain row.
- `FoldedRows`: rows folded under a row of their own in the same card, with "Show" or "Hide" at its end.
- `Fold`, `folds`: has a screen reader hear a piece as expandable, or to collapse while it is open, such as `FoldingRow`
  and the handle of a `PullDown`.
- `DetailText`: a row's detail, small muted text with its terms underlined, for such a line outside a row too, such
  as the day card's status line.
- `ActionRow`: a row alone in its card that acts at once and opens nothing, such as a reset.
- `Pill`: a few words that stand out on a ground of their own and are no button, such as a row's mark or the time left
  on the banner.
- `BesideOrUnder`: a leading part with a trailing part at the far end beside it when both fit, on a line under it
  otherwise: a row's title and value (`RowFrame`), or Today's date line. Text in the leading part wraps to make room,
  such as a row's detail, unless it is `OnOneLine`, as its title is.
- `OnOneLine`: keeps a text in a `BesideOrUnder` on one line where it can be, so what is across from it goes under it.
- `LineWithEnd`: an optional start part, a `BesideOrUnder`, and an end part always last on the first line: the frame
  of `RowFrame`, and Today's date line with its bell.
- `RowFrame`: the frame every row shares. Build a row with a switch or radio button on it, so the whole row is the
  one control. Its `trailing` part, a value or buttons, sits at the end when it and the title each fit on one line,
  and under the title otherwise, so no word of the title breaks. With `titleWraps` the title wraps and steps down in
  size first, and `trailing` goes under it only where a word would still break. `start` stands where the icon would.
- `NumberTile`: a step's number in the tile an icon has, as a row's `start`, for a list to follow in order.
- `PageTitle`: the title at the top of a tab's page.
- `wholePage`: a page over the whole window: its background, clear of the system bars, the camera and the keyboard.
- `scrollingPage`, `pagePadding`, `pageSides`: a full-width page that scrolls, at least `minHeight` tall if given, a
  page's margins (a row's at the sides, room at the foot) on their own, and the side margins alone, for what sits
  above a scrolling page.
- `rowSpace`: a row's width and padding, shared by `RowFrame` and a row of headings such as `CheckGrid`'s.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/FillOrScroll.kt`

- `FillOrScroll`: a page of one scroll level whose middle part takes the height the parts above and below it leave,
  down to a floor, and only then scrolls, such as Today's round button. A scrolling `Column` cannot do
  this: its weighted child gets no height once the rest overflow.
- `inView`: scrolls the page to a part once it is shown, such as the answer of a shailah that waits.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Buttons.kt`

- `MainButton`: the page's main action; `afterFields = true` leaves the gap it needs under fields. It takes other
  colors where the action has its own, a second line under its label, the share of a countdown already over, which it
  fills darker, and what a screen reader says a tap does.
- `SaveFileButton`, `SaveFile`: the main button that saves a file through the platform's `saveFile`, then says
  whether it was saved, such as an export or a problem report, with an optional step once it is, such as clearing a
  passphrase.
- `QuietButton`: an action in words, in the text color or a given tint, such as dialog buttons and "All times". It can
  be off, as Cancel is while what it would stop cannot be, and `atEdge` lines it up with a text over it.
- `OutlineButton`: an outlined action on its own line, such as Unlock.
- `StepButton`: − or + beside a number.
- `IconAction`: a `LineIcon` alone as a button, such as Back and Close; `filled` sets it on a muted disc, and `dot`
  marks it when something is wrong, such as Today's sync icon.
- `IconToggle`: an on/off setting as a `LineIcon` alone, in full ink while on and outlined while off, read aloud
  with its state, such as the zmanim strip's Another city and All times.
- `LevelIcon`: a switch of three levels in a pull-down strip, filled, outlined or plain, read aloud with its state, such
  as the calendar strip's 12, א and candles.
- `LinkLine`: a short line of text with a chevron that opens something, such as "2 Shailos" or a day ahead on
  Today. `strong` puts it in full ink; with no tap it is the same line as plain text.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Links.kt`

- `linkOpener`: opens a link outside the app, in the browser, the GitHub app or an email app, and hands back false when
  Android has no app for it (an iPhone never tells), such as About's links and What's new's link to the changelogs.
  Never call `openUri` in a screen.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Clip.kt`

- `textCopier`, `plainClip`: copies a text to the phone's clipboard, then calls back, such as Report a problem's prompt;
  and the clipboard's entry for a text, on each phone.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/QrCode.kt`

- `QrCode`: a text as a QR code for another phone's camera, black on white in either theme, with a name for a screen
  reader.
- `qrModules`, `QrModules`: its squares, worked out on each phone by what that phone has.
- `readQrCode`: what a QR code in a camera's picture says, on Android; the iPhone's camera reads one by itself.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Press.kt`

- `Modifier.press`: the one tap, with the theme's touch feedback, for anything that is not already a shared button,
  chip or row (a day square, a calendar icon, the round button), with an optional name said aloud. A piece can
  follow the press through its interaction source, as the round button does to squeeze. Never call `clickable` in a
  screen. With no tap it adds nothing, for a piece that is sometimes only shown, such as a picture under Help. A showcase's
  finger finds it by its name aloud, or by `showcased`, given one where a screen reader reads the piece's own text.
- `Modifier.holdOrTap`: a long hold and a tap on the same spot.
- `rememberPastDoubleTap`: wraps a button's tap so a double tap on what was here before does not press it too, in
  `NoticeDialog`, on the first run's steps and in the tour.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/parts/RoundButton.kt`

40seah's own piece, so it stays in the `ui` module.

- `RoundButton`: the round main button on Today, its fill and outline the next action (a cookie of nine, four or
  twelve lobes that morphs on a spring), with an optional ring whose tone can quiet the fill. At any size
  from the small to the full one it is the full one scaled, and its label fits its face. With no tap it is a picture
  of one, such as the FAQ's.
- `StatusRing`: the ring around it, in segments for the status.
- `INNER_SHARE`: the share of a ringed button's width its face takes, for tests that find the button by its face.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Surfaces.kt`

- `Modifier.raised`: soft depth for anything that sits on the page, such as a card of rows, the month's sheet or a
  floating note: the app's soft shadow under a surface-colored shape with a hairline. Never build a card of your
  own.
- `Modifier.sunken`: a quiet muted surface set into the page rather than raised from it, such as the calendar's
  switch or the testing notice; in another `fill`, a step's picture.
- `softTintColors`: a calendar tint's color at its top and its foot, lit from above by the palette's `sheen`.
- `drawSoftTint`: a calendar tint with soft depth, those colors from top to foot over a faint unblurred shade, for
  a tint drawn in a `Canvas` such as a day's bands.
- `drawOutlinedTint`: a calendar tint too pale to show by itself, in a line that is open where its stretch runs on.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/NamedActions.kt`

- `namedActions`: what a swipe does, offered by name to a screen reader.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Swipe.kt`

- `SwipeRow`, `SwipeAction`: a row that answers when swiped one way or the other, showing the answer's color and
  name under it and offering both to screen readers (the open-shailos list).

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Window.kt`

The app's frame, as Material's navigation suite places it for the window.

- `TabFrame`, `FrameTab`: an app's tabs around its screen: a short bar along a phone's foot, its labels beside the
  icons on its side (600 dp wide or more), a rail on a tablet; the screen gets `wholePage` for the
  room left, clear of the system bars and a camera at the side. An app's tabs are a `FrameTab` each, a name and an icon
  (40seah's `Tab`). Material hides the bar or rail while a page covers the whole window.
- `OnTabTappedAgain`: what a page does at each tap on its tab while it is on show, such as scroll to its top. A
  `HomePager` and a `Banner` in it go home by themselves.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/parts/AppMark.kt`

- `AppMark`: the store's icon on its raised, rounded tile on Welcome.
- `AppIcon`: one of the app's icons as a row's tile, or cut to another size and shape, from the layers of Android's
  launcher icon, which the build copies from androidApp.
- `LAYER_TO_ICON`: how much larger such a layer is than what the phone shows of it.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/parts/TestingNotice.kt`

- `TestingNotice`: says the minhag presets are not yet reviewed by a rav, until `Presets.REVIEWED_BY_RAV`; on Welcome,
  the Minhag card and setup's Minhag step.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/PullDown.kt`

- `PullDown`: a page that pulls down to uncover a strip of quick settings above it, with a first-run hint that a
  touch ends (the calendar and the zmanim page). The strip is one line of icons. A list that scrolls inside it hands
  the pull over once it is at its top. Its content is given the handle to place, which opens or closes the strip when
  tapped and is read aloud as expandable, and can read how far it is pulled down. A window opened from the strip, such
  as the date picker, stays when the strip closes.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Pager.kt`

- `HomePager`, `HomePagerState`, `rememberHomePager`: pages counted from a home page (this month, today), swiped
  between, with `go` to move to a page and `shown` for the one on show (the calendar's months, the zmanim's days).
  `toToday` is the Today chip's action for a page, null on the home page. In a `TabFrame`, a tap on the tab already
  on show goes home too.
- `PagerHeading`: a page's heading in it: a title, a muted line under it and the Today chip when away from home.
- `PageHeading`: the same heading over a page that is not in a pager, with what it is given at its end.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Chip.kt`

- `Chip`: the one chip. It can be one of a few choices, or a small button. It can be outlined or filled, with an
  optional dot or `LineIcon` and its own tint. A long text wraps inside it.
- `ChipsBlock`: chips side by side, wrapping, inset to line up with a card's rows, under an optional muted title with
  a row's gap above it.
  With `choices` they are one set of choices for screen readers; `centered` puts them and the title in the middle.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Notes.kt`

- `Note`: muted text that explains something on a card.
- `TitledNote`: a title over a `Note`, then any buttons: the body of a notice or an offer on a card, or one of several on
  a page, with `isHeading`.
- `Hint`: a small muted line beside what it explains, such as "Saving automatically".
- `FloatingNote`: a short message on a card floating over the page, such as the celebration's line.
- `Modifier.sayChanges`: has a screen reader say a text when it appears or changes in place, such as "Copied".
- `Messages`, `rememberMessages`: short messages at the foot of a page, each with an action such as Undo: Material's
  snackbar in the app's colors. `say` shows one in place of the last, and `Bar` is where they show.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Banner.kt`

- `Banner`, `BannerPage`: cards at the top of a page, one showing, swiped between, with their dots and the hint that
  slides them and names a new one. It says which card was shown; the app keeps it. In a `TabFrame`, a tap on the tab
  already on show goes to the card it has for `home`.
- `BANNER`: the name a showcase's finger finds it by.
- `PassedBar`: how much of a stretch of time has passed.
- `BannerPadding`: the margins of its card.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Tiles.kt`

- `TileGrid`: tiles side by side in Compose's own `Grid`, as many as fit, each glided to its place when the order
  changes, and held by a `TileDrag`.
- `Tile`: one fact on a card of its own.
- `TileText`, `TileMarks`: what it says, and its marks, each with the words a screen reader has for it.
- `TileTone`: how a tile stands out: lifted, faded once it is over, or a caution. Its colors are worked out here.
- `TileSize`: large, small or a line of a list, by the key a phone keeps.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/TileDrag.kt`

- `TileDrag`, `rememberTileDrag`: the tile held and what it would be dropped on (`over`), for the page to show the order
  of that drop while it is held; `onDrop` gets the `Drop`.
- `Drop`: where it is let go: in the place of another tile, on the pin or on the bin.
- `Modifier.heldBy`: lets a tile be held and dragged.
- `Modifier.scrollsFor`: scrolls the page while a tile is held at its edge, and lets no other finger touch it.
- `DropTargets`: the two places that rise while a tile is held: the pin, a clock for one that is pinned, and the bin.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Fields.kt`

- `LineField`: text to type. It can be one line or a growing note, with an optional label and hint.
- `SearchField`: what to look for, with a cross that clears it, over what is found on the same page: the city search and
  the search on Settings.
- `FoundRows`: what a search found, a row for each, or the words for nothing found.
- `SecretField`: a passphrase, on Material's secure field: hidden but for the last letter typed, never copied, with
  a note under it that can show an error.
- `fieldColors`: a field's colors, its label, outline and cursor clear on a dark card while typing, for a field Material draws itself.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/CardParts.kt`

- `CardPage`: the page of a place gone into, such as a setting card, the open-shailos list or the week of bedikos,
  with its title and Back, an optional `end` in the top corner, such as a question mark, a scrolling body and an
  optional pinned bottom, which scrolls after the body while the keyboard is open.
- `PageFrame`, `HeaderRow`, `PageFoot`: what `CardPage`, `StepPage` and `SheetPage` stand on: a top row, a scrolling
  body and a row at the foot, the top row itself, Back or Close with what each page puts after it, and the row at the
  foot itself.
- `LocalPageHeight`: how much a page's body shows at once, for what has to be seen whole.
- `wholeSquare`: a square as wide as there is room, up to the most given, and whole on its page: a QR code, the
  camera's picture that one is read from, and the compass, which leaves room for what is over it.
- `PageHeader`: the top row of a page, Back, a large title and its `end`, or on a sheet Close and a small centered title, or
  Back where it `closes` nothing (a page inside a sheet). The phone's Back goes through the app's back stack, which
  closes the page as its Back or Close does; inside a sheet it closes the whole sheet, while the header's
  Back goes back one page.
- `Choices`: one of a few options, each a row with a radio button, an optional note and an optional `picture` at its
  start. Use it for any pick-one list.
- `GroupedChoices`: `Choices` under a heading for each group, such as the zmanim app's presets.
- `ChoiceSection`, `ChoiceRow`: the section and the row `Choices` is made of, for the rare list that needs its own
  rows. `ChoiceRow` takes an `end` of its own after the radio button, such as to remove the option.
- `SwitchCard`: a switch alone in a card, with what belongs to it shown while it is on.
- `ToggleRow`: a row with a switch.
- `OpenToggleRow`: a row that a tap opens, with a switch of its own that a screen reader names.
- `CheckGrid`: rows of check boxes under named columns, such as the bedikos of each day by time.
- `Stepper`: a number with − and + beside it.
- `WordsStepper`: the same for a value of words, which wrap on a small phone.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/StepPage.kt`

- `StepPage`: one of a few pages gone through in order: a picture, a large heading and a line under it, then
  its content, with its button, if any, always at the foot, a bar with a part for each step, Back and, given one, Skip.
  The keyboard, a short window and large text take the picture's room. A screen reader says the heading as the page
  comes.
- `StepHeader`, `StepTitle`: a step's top row and its heading with the line under it, for `StepPage` and `StepPager`'s
  pages.
- `QuestionPage`: a `StepPage` of an app's first run that asks one thing, with Continue at its foot unless given another
  button, and Skip if told what it does. 40seah's `Question` is one, for its own steps.
- `SoftOutline`: the app's soft shapes, Material's own, by their lobes; the round button's outlines too.
- `SoftShape`, `PictureIcon`: a step's picture: a `SoftOutline` with something in its middle, such as a large `LineIcon`.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/StepPager.kt`

- `StepPager`: pages swiped through in order, as a tour's, on Compose's `HorizontalPager`: Back, the bar, Skip and the
  button stay as in a `StepPage` while the pages move between them. Pages round a home page are a `HomePager`.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Showcase.kt`

- `Showcase`: plays the app's own screen in a frame, smaller or from close. It takes no touch and no focus, a screen
  reader passes it by, and a sheet in it (`BottomSheet`, a term's page) opens inside it. A low frame lays the screen
  out low; `phoneTall` keeps a phone's height, for a page with a whole month.
- `ShowcaseState`, `rememberShowcase`: what plays in it: `rest` waits, `tap` has a finger tap a piece, `swipe` turns a
  `Banner` to its next card, `pull` pulls a `PullDown` open by its handle, and `closeOn` and `wide` move in and out.
  A paused one begins nothing new, but what the app's own page moves by itself goes on; with less motion, `still`,
  there is no wait and no finger.
- `showcased`, `ShowcasedNode`, `LocalShowcase`, `ShowcasedSheet`: how the finger finds a piece, by what a screen reader
  calls it, on the sheet that is up if one is.
  `Modifier.press`, `IconAction`, `ListRow`, a `Chip` that is a button, `Banner` (`BANNER`), `TermText` and `FoldingRow`
  have it already, so a piece drawn with them needs nothing more.
- `SHOWCASE`: the test tag on the frame, by which the sweeps leave out what the frame cuts off on purpose.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Pickers.kt`

- `DateDialog`: picks a date, on Material's picker, optionally between an earliest and a latest day. Its title shows
  the Hebrew months of the month on show and its headline the chosen day's Hebrew date.
- `GoToDate`: the calendar icon in a paged screen's pull-down that opens `DateDialog` on the page on show, limited to
  the pages the screen reaches. Used by the calendar and the zmanim page.
- `TimeDialog`: picks a time of day, on the language's clock, under a title that says what it is the time of, such as
  the day. In a window with no room for the clock (`Sizes.ClockWindow`) the time is typed.
- `ChoiceDialog`: picks one of a short list, under an optional note, with an optional last line that opens something
  else, such as a search.
- `TextDialog`: a line of text to type.
- `askFirst`: asks before a step that changes much, such as resetting Custom or answering a shailah Niddah from
  the open-shailos list, in lines of text such as what the step would change; the call it gives holds the step's
  value until she confirms, and its Cancel can say something else. A button under the first line (`more`) can open a page
  that says more of that line. Every confirmation uses it, never a sheet of its own.
- `NoticeDialog`: something she has to answer, such as `SavedDialog`: it stays until one of its one or two buttons is
  pressed, and a double tap on the window before does not answer it. It takes an optional `LineIcon` in the palette's
  `warning` color beside its title. All of it scrolls, so its buttons can be reached at the largest text on a short
  screen.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Sheets.kt`

- `SheetPage`: the entry screen's page, a task to finish or cancel: Close on a disc and a small title, a scrolling
  body and a pinned footer, which with `footerScrolls` scrolls after the body in less than its `footerRoom`. It stands on
  `PageFrame`. A place gone into, such as the open-shailos list, is a `CardPage`, with Back.
- `BottomSheet`: a sheet that rises from the foot over the page, such as a day's card. With a
  `title` it is a short card with Close and the title on top and its content in a page's margins, such as Today's
  notifications card. A term tapped in it opens its explanation in place of its content, with Back.
- `ExplainingSheet`: a `BottomSheet` that opens on an explanation page, the card `Explained` shows.

### `design/src/commonMain/kotlin/app/fortyseah/design/parts/Explanations.kt`

Tap a term to see what it means. A text marks a term as `[the words shown](term_key)`; the shared text
pieces (`Note`, `Hint`, `LinkLine`, a row's detail) underline it where it first appears on the page, and a tap opens
its page.

- `Explanation`, `ExplainPage`: what a page shows, a title over a body that may mark terms of its own, and the page,
  with the term it explains.
- `Glossary`: an app's terms by key; a key it does not know shows as plain words.
- `Explainer`, `LocalExplainer`: opens a page, for a tap of a screen's own, such as Today's status word.
- `Explained`: the app's root, whose terms open their pages in a bottom card over the app.
- `ExplanationHost`: a bottom card's content, or the page a term in it opened, with Back, which comes back to the
  content as it was left, scrolled and with its rows open.
- `TermText`: text with its marked terms underlined. Use it for any caller's text a shared piece shows, and for a
  screen's own marked text outside the shared pieces.
- `TermPage`: a page of its own for underlining, so a term underlined on a page under it is underlined again here.
  Every page of the app's back stack and every page of a card is one.
- `termWords`: the words a text shows for a term it marks, such as a title taken from a marked text.
- `plainTerms`, `markedTerms`: a text's words without their marks, for text shown outside a `TermText` such as a
  dialog's, and the keys it marks, for tests.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/entry/Countdown.kt`

- `CountdownArea`: the entry screen's foot: its hint, Submit or Save, which the countdown fills, or a button for each
  answer to when it was, and Delete when editing, which asks first. A Back gesture held over it pauses the countdown.
- `AnswerButton`, `answersTo`: a button that takes Submit's place, and the answers to what a draft asks: its days or
  nights, or Now, with its time, and Earlier.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/entry/SavedDialog.kt`

- `SavedDialog`: the window that confirms every saved entry, or past periods saved together, with the city and a
  button to correct it.
- `entryLines`: a saved entry in words, for a dialog about it: its type, its day or night, any time and answer, and its
  city, with the nightfall a mikvah entered ahead counts from. The saved window and Delete's question both show it.

## Text

All on-screen text comes from the resource files, in the languages `docs/rules/text.md` says. Build text with these,
never by hand.

A text lives in the lowest module that shows it, once (`StringsTest`). A file that shows another module's text
imports that module's `Res` under an alias, `DesignRes`, `CalendarRes`, `ZmanimRes`, `DiagnosticsRes` or `ShellRes`,
beside its own.

### `design/src/commonMain/kotlin/app/fortyseah/design/text/DateTexts.kt`

- Time:
  - `timeText`: a clock time on the clock the phone is set to ("4:29 PM", "16:29"), from a time or from an instant
    and time zone; without AM or PM where a line has no room for it.
  - `LocalUses24HourClock`: whether the phone shows the 24 hour clock, as its own setting says, whatever the app's
    language. `App` provides it.
  - `clockTime`: a time with no screen open, as for a notification.
  - `clockText`, `amOrPm`: the one place a clock time is built, and the text that marks it "AM" or "PM".
  - `exactTimeText`: a time to the second, "7:18:04".
  - `largeTimeText`: a time in very large text, its "AM" or "PM" small beside it.
  - `countdownText`: a stretch of time to the second, "5:32:10".
  - `weekdayTimeText`: "Shabbos, 3:10 AM".
- Dates:
  - `shortDateText`: "Thu, Dec 17".
  - `dayMonthText`: the same inside a sentence, "Dec 17".
  - `dateTimeText`: "Shabbos, Dec 12, 3:10 AM".
  - `weekdayText`, `shortWeekdayText`: "Friday", "Fri".
  - `weekdayDateText`: "Friday, Dec 11".
  - `nightText`: what people call the night that begins on an evening, "Thursday night" or "Motzei Shabbos".
  - `nightDateText`: the same with its date, "Thursday night, Apr 22".
  - `dateLineText`: two parts of one line, or a list of them, joined: "Friday · 26 Kislev" or "4:29 PM · Brooklyn, NY".
  - `dateLineOrNull`: the same for a list that may be empty, which gives null.
  - `dayTitleText`: the day card's heading, "Sun, Dec 6 · 26 Kislev".
- Months, in either calendar:
  - `civilMonthYear`, `hebrewMonthYear`: "December 2026", "Teves 5787".
  - `civilSpan`, `hebrewSpan`: the months a stretch of days spans, "Kislev – Teves 5787", or one month; across a new
    year, each month with its year.
- Hebrew dates:
  - `hebrewDateText`: "1 Teves", or "א׳ טבת".
  - `hebrewNumber`: a day or year in Hebrew letters where the language writes them so, else in digits.
- KosherKotlin's names, never respelled or listed again:
  - `hebrewMonthName`: a month's name, with Adar of a leap year as Adar I.
  - `holidayText`: a day's holiday or fast and its Rosh Chodesh, or null.
  - `parshaText`: a parsha's name.
- `readingText`: the day's piece of a `Limud`, by the names of the library it is from, or null before its cycle began.
- `appLanguageOf`: the app's language ("en", "he" or "yi") for a phone's language code, old or new.
- `ENGLISH`, `APP_LANGUAGES`: English's code, the default and the language text is first written in, and the app's
  three languages, English first. Never write the codes out.

### `design/src/commonMain/kotlin/app/fortyseah/design/text/Words.kt`

- `named`: a module's text by name (`Res.allStringResources.named("rule_$key")`), dots and dashes read as
  underscores, so a rule, preset or time named by its key needs only its strings.
- `namedOrNull`: the same, or null where the module has no such text.
- `onOff`: "On" or "Off" under a switch's row.

### `design/src/commonMain/kotlin/app/fortyseah/design/text/ZmanNames.kt`

- `CalendarTime.title`: a time the calendar counts by, named by its zmanim table row (`zman_nightfall`).
- `RestTime.title`: "Candle lighting" or "Havdalah", for when Shabbos or Yom Tov begins or ends.
- `zmanName`: a zman's name as the app shows it. Any piece that writes a zman's title asks for it here.
- `zmanText`: a text of how a zman is found, with its value, in the app's own words where it has any.
- `Words`, `wordsText`, `Words.read`: a shared text with its values, written once and read on a screen, or with none
  open, as a notification does, by the app's own words.
- `LocalZmanNames`: an app's own words for some of the zmanim, given over its screens; 40seah gives none.

### `design/src/commonMain/kotlin/app/fortyseah/design/text/Project.kt`

- `REPOSITORY`: the project's code on GitHub, which every link to it starts from.
- `HELP_ADDRESS`: where a person writes to the project.
- `repositoryFile`: a link to one file in the repository, as `main` has it (the changelogs, the privacy policy).

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/text/ZmanimTexts.kt`

- `minutesText`, `minutesWords`: "18 minutes" or "58.5 minutes".
- `measureText`, `Measure.words`: how a time is measured, as a setting's value: "16.1°" or "Magen Avraham, 72 minutes".
- `shitaText`, `Shita.words`: a shita's label: its measure, or a text by its key where the library gives none ("When two
  stars come out").
- `authorityText`: whose shitos they are, by the name each has in the shitos' texts (`shita_gra`).
- `warningText`: what the library warns of in a shita, "Only to be stricter".
- `MinhagGroup.title`: a `MinhagGroup`'s name, "Ashkenazi": the heading over its minhagim, or its row and its page.
- `aboutText`: what a luach time is, and on which days it comes (`zman_dawn_about`), in the app's own words.
- `howText`: the quiet line under a row of the Zmanim page, "72 minutes after sunset".
- `timeNote`: what is said beside a time: why it has none, or the date of one that is not on the day's own. Given a
  `ZmanFact`, also why another time stands in place of one that the sun does not reach.
- `noTimeText`: why a time does not come where the sun does not rise, set or go down far enough.
- `otherDateText`: the date alone, for a time that is not on the day's own.
- `timeOrDash`: a clock time, or a dash where the day has none.
- `durationText`: a length of time in its two largest units, "3 h 5 min" or "2 d", and "3h 5m" where it `isShort`.
- `leftText`, `agoText`: that length as "in 26 min" and "26 min ago".
- `awayText`: how far a zman is, "in 26 min" or "passed 26 min ago".

### `ui/src/commonMain/kotlin/app/fortyseah/ui/text/Texts.kt`

40seah's own names, built on the date and time text above.

- `typeName` and `typeNameResource`: an entry type.
- `kindName`: what a shailah is about.
- `answerName`: a shailah's answer as a choice.
- `answerState`: a shailah's state on a line of its own, that it waits or its answer.
- `shailahState`: what a shailah is about with that state, under it on the day card.
- `onahName`: "Night onah" or "Day onah", and for an `OnahDetail` whether it asks only for a bedikah.
- `onahWhen`: a day already in words with its onah, "Wednesday night".
- `onahOf`: a date's onah by its weekday, "Wednesday night", and the night after Shabbos "Motzei Shabbos".
- `onahDateText`: the same with its date, "Wednesday night, Dec 16".
- `slotName`: a bedikah's place in the day: "Morning", "Before sunset", "After onah" or "Before
  the mikvah", and for a tick also "During onah".
- `nightName`, `nightText`: a mikvah's night as she calls it, "Tonight" or "Last night", alone or with its date; null
  for any other night.
- `askedDayLines`: a day or a mikvah's night the entry screen asks about, and the date to stand under it: "Friday" or
  "Friday night" over "Dec 11", and while they are, "Today", "Tonight" or "Last night" over "Fri, Dec 11".
- `entryDateText`: when an entry is, "Thu, Dec 17, 3:10 AM"; its day alone for a type with no time of its own, and
  "Thursday night, Dec 17" for a mikvah.
- `textInPlace`: a text and the city its time or day is for, "4:29 PM · Brooklyn, NY": the one way a card names a city;
  never for a notification, whose times `reminderText` gives their city. A place with no name shows its coordinates,
  unless it is passed as `current` too.
- `statusText`: one status line on screen: given a place, with its city when it says a time, a day or a night; given a
  time zone, without, as Today shows it. Never for a notification.
- `dayNameText`: what people call the day, for Today's date line.
- `text`: a caution's line and an onah's rule on Today, found by name (`status_caution_<name>`, `reason_<name>`).
- `onahText`: what Today's Why says of an onah under its name, its times then every reason, one to a line, the place
  a trip makes it begin or end by among them.
- `onahTimes`, `onahReasons`: the two apart, the times with their city, for the day card's folding rows.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/text/Term.kt`

- `Term`, `key`, `title`, `about`, `page`, `glossary`: every term the app explains, with the key texts mark it by,
  its title (the app's own name for it where it has one) and what it means (`term_<key>`). A new term is one entry
  here and its strings.
- `termsByTitle`: the terms in the order of their titles on screen, for Help, Terms.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/text/ReminderTexts.kt`

These are for a notification's wording, outside any screen, and for Today's notifications card.

- `reminderText`: a reminder's words, each time with its city where one is given ("5:17 PM - Brooklyn").
- `reminderChannelName`: the channel's name.
- `reminderDoneLabel`: the Done action that checks a bedikah off from its reminder.
- `ScheduledReminder`, `scheduledReminders`: the reminder schedule in words, read from the model, for each phone's
  scheduler, with what a bedikah's Done checks off; over as many days as the phone needs set ahead.
- `ScheduledBackup`, `backupReminders`: the reminders to open the app, for a phone that may stop the others while it
  goes unopened.
- `phoneNotifications`: both of these as `shell` is handed them, on either phone.
- `RecentNotifications`, `recentNotifications`, `CardNotification`: Today's notifications card in words, the next
  notification and those already due that still matter, each with when it goes or went, in full words even with
  Hide notification details on.
- `checkOffReminder`: Done on a bedikah reminder, from what `ScheduledReminder.done` gave the notification.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/RuleText.kt`

- `textNamed`, `textNamedOrNull`: a string by its name, for the names built from a key below; or
  null where there is none.
- `mekorosText`: the text of a part of a rule's halacha in Mekoros, or null where there is none.
- `ruleTitle`: a rule's title.
- `groupTitle`: a topic's heading.
- `optionLabel`: an option's label.
- `shortRuleTitle`, `shortOptionLabel`: the same two in the few words a row of the Custom list has room for
  (`rule_<key>_short`, `option_<value>_short`), or the full text where there is no short one.
- `ravQuestionTitle`: the title of a question for her rav, its rule's or `rav_question_<key>`.
- `presetTitle`, `presetName`: a preset's name (`preset_<key>`, so a new preset needs only its strings), as a resource
  and as shown.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/text/LuachTexts.kt`

- `ZMAN_NAMES`, `ZmanName`: the zmanim app's own names of the zmanim in each language, whole and short.
- `shortZmanName`: a zman's short name, for a tile or a card's dots.
- `OwnZmanNames`, `ownZmanNames`: the zmanim app's words for the zmanim, given over a screen as `LocalZmanNames`, or
  read by `Words.read` with none open. It also hands back what is read in it.
- `sunLine`: what the zmanim app says over the times of a far northern day.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/text/TodayTexts.kt`

- `tileName`: what a `Tile` of Today is of, a zman, a limud or a widget, whole or short.
- `tefillahName`: the tefillah of one of the day bar's windows.
- `omerText`: "3 weeks and 4 days".
- `restEndText`: when Shabbos or Yom Tov is over, "Shabbos ends: 8:42 PM".
- `restTimeText`: when a rest begins or ends, with its weekday unless it is a plain Shabbos.
- `restDayText`: that weekday alone, null for a plain Shabbos.
- `dayText`: the day it is, over Today: "Monday, Dec 28", "Monday night", or when a Shabbos still on ends.
- `isDaysAway`: whether a zman of some days only comes a day from now or later, so that its time needs its day.
- `openText`: what a time over by his shita alone is still open by, "Until 9:36 AM · Ba'al HaTanya".
- `fromText`, `untilText`, `nightsLeftText`: when a month's Kiddush Levana begins and ends, and how many nights are
  left.
- `civilDayText`: the weekday of a civil date, or "Motzei Shabbos" for its evening.
- `moladText`: a molad by its civil date, "Thursday, 11:55 PM + 5 chalakim".
- `shareText`: a day's times as a text to send.
- `namedText`, `namedTimeText`: a name and what it is, "Molad: Thursday, 11:55 PM + 5 chalakim"; a zman's name and its
  time, "Shkiah: 4:36 PM".

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/text/MatterTexts.kt`

- `matterWords`, `MatterWords`: all that a card of the banner says of its `Matter`: its names, its time or words, how
  far it is, and the lines under it. The banner and the widget of the next zman both read it.
- `chipText`: how long until a `ZmanFact`, or since it: "in 42 min".

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/text/CompassTexts.kt`

- `markName`: what the compass points out, Yerushalayim or mizrach.
- `directionText`: where a mark is from a place, "Southeast · 127°", or that it is not known.
- `degreesText`: a direction in whole degrees, "127°", a full circle told as 0.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/text/AlertTexts.kt`

- `alertText`: what an alert before a zman says when it rings.
- `title`, `before`, `how`: an alert's name, how long before its zman it rings, and that with a shita of its own.
- `ringDayText`: the day an alert rings, as he would say it now: "Today", "Friday", "Motzei Shabbos, Mar 6".
- `alertNotifications`, `alertChannelName`: all that the phone is handed for his alerts, and their name in its settings.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/SettingsTab.kt` _(selected)_

- `LuachCard`: a settings page of the zmanim app over the tab he came from, with its title and the way back.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/ZmanimPages.kt` _(selected)_

- `presetText`: a preset's name with how many of its zmanim he changed, "Gra, 2 changed".
- `ShitaRows`: a zman's shitos to pick from, each with its time on a day; his own page and an alert's show the same.
- `rememberCanGoByHeight`: whether netz and shkiah can go by the height of his town; null until it was read.
- `OnDayShown`: a page's times for the day of the sheet it was opened from, under that date, or for today.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/HelpPages.kt` _(selected)_

- `HelpTopic`: a subject of the zmanim app's Help. A new one is one entry and its texts.
- `HelpRow`: the row under a setting that opens the help on it.

## Shared definitions

Data that several screens read lives on one definition. When a new kind, card or tab needs its title, icon or
color, add it to the enum's entry, never to a `when` somewhere else.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/AppModel.kt` _(selected)_

- `AppModel`: the one object the phone holds. Each job is a part of it with a file of its own, listed below, and a
  screen or a test calls the part: `model.entry.press(action)`, `model.pages.open(card)`. A new job is a new part, never
  a member added here; a part takes the parts it needs when it is made, and never the whole model.
- `settings`, `calendar`, `reminders`, `pages`, `saves`, `shailahs`, `entry`, `bedikos`, `updateCheck`, `sync`, `setup`,
  `records`: its parts.
- `sharing`: the two phones' sharing as `:data` keeps it, or null where it is not offered. Every pairing, sync and stop
  goes through `sync`.
- `offers`: whether this phone can open a card or sends a kind of reminder.
- `locations`: 40seah's `LocationKeeper`. `ownPlaceNeeded` says that her place has to be asked for once setup is over,
  and `placeNeeded` that no screen can be drawn before it is.
- `APP_NAME`: the app's name, never translated, in file names and reports; Welcome shows the same as `app_name`.
- `WEBSITE`: the app's own website, which About links to.
- `changelogs`: 40seah's changelogs for What's new, from the app's files, with the repository's for the whole list.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/ShitosKeeper.kt`

- `ShitosKeeper`: the part of `LuachModel` that keeps whose shitos he goes by and what he changed of them.
  `clock` and `shitos` are what every list of times is worked out with. `byHeight` has netz and shkiah go by the height
  that `LuachModel.learnHeight` read for his place.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/TodayKeeper.kt`

- `TodayKeeper`: the part of `LuachModel` that keeps his tiles, how they look, which zmanim may take the banner and the
  cards he was shown; `dropped` is his tiles after a drop, which the page shows before he lets go too.
- `TileShows`: what names a tile, its short name, its whole name or its icon.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/AlertsKeeper.kt`

- `AlertsKeeper`: the part of `LuachModel` that keeps his alerts before a zman: `save`, `remove`, `of` a zman.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/model/TileOrder.kt`

- `pinned`, `following`, `placedOn`, `without`: his tiles after he pins one, lets it follow the day again, drops it on
  another or removes it.
- `inOrderOf`: his tiles in the order they stand on the page, before one of those.
- `arranged`: Today's tiles as they stand on the page: each pinned one in its own place, the others by the clock.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/model/BannerPlace.kt`

- `BannerPlace`, `placeAt`, `pageFrom`: the card he left Today's banner on, and which one it is on when he comes back:
  his own, or the one that leads once something has changed. `LuachModel.bannerPlace` keeps it, and `openToday` starts
  over, as the app first opens.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/model/ZmanChoice.kt`

- `ZmanChoice`: a zman whose shita is his to choose: the one it goes by, the common ones and the rest, with their times.
  `DAILY` and `OCCASIONAL` are the zmanim the settings page lists.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/model/ChanukahRow.kt`

- `how`: when a `ChanukahLighting` has the candles lit, "At tzeis".
- `chanukahRow`: the row of the Chanukah candles on a day's list, or null.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/ModelCore.kt` _(selected)_

- `ModelCore`: what every part works through, and what `AppModel` is built on: the phone (`platform`), the clock
  (`now`), and `revision`, which the store raises by itself each time it saves, so that screens read again. A part is
  handed the store beside it.
- `readAgain`: raises `revision` for what screens show and the store does not hold, such as a permission. A write to the
  store never needs it.
- `ModelWorkings`: marks what only the parts may call, of the core and of each other, and a part opts in to it
  (`SingleSourceTest`). What one part needs of another is `internal` and marked so, never public.
- `mayEdit`: whether a tap may write.
- `isToday`, `standing`: whether a moment at a place is today there, and a stored entry unless it is gone or deleted.
- `refused`, `sawRefused`: a tap would have changed another phone's calendar, so `App` says so in a window until OK.
  A screen asks nothing first: every writer in a part begins with `mayEdit`, which sets it.
- `flag`, `setFlag`: a `Flag` (`PhoneSettings.kt`). In a screen, `rememberFlag` reads it again when settings change.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/Remember.kt`

- `rememberFlag`: a `Flag`, read again in a screen when settings change.
- `rememberHalachic`, `rememberNotificationPrefs`, `rememberShitos`, `rememberPlace`: the halachic settings, the
  notification settings, the luach list and the place times are worked out for, read again in a screen when settings
  (or, for the place, the location) change.
- `rememberCalendarView`: what the calendar shows, read again when it changes.
- `rememberFromPhone`: `shell`'s, also read again once the phone finds her.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/Card.kt`

- `Card`, `title`, `under`: a setting card, which `PagesModel.open` opens.
- `Rule`, `SearchedRule`, `Zman`, `Topic`: the cards that show a rule, a time or a page of the FAQ, each with what it
  shows.
- `MekorosGroup`, `MekorosMinhag`, `MekorosTopic`, `Halacha`: the pages of Help, Mekoros: a group's minhagim, a minhag,
  a topic's halachos and a halacha.
- `Minhagim`, `MinhagChanges`: a group's minhagim to pick from, for her or as Custom's base, and what a switch to a
  minhag changes.
- `mekoros`: the page of Mekoros that a card's question mark opens. A card with sources of its own gets a line here.
- `CardKind`, `icon`: every other card, one of each, with the icon on its Settings row, or the card that has its row.
  `AppModel.offers` says whether this phone can open one.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/SettingsModel.kt` _(selected)_

- `SettingsModel`, `halachic`: her minhag and its rules, her rav's answers and her decisions, and what the phone keeps
  for itself; every change to them is made here.
- `afterChoosing`, `keepsCustomRules`: her settings as a pick of a minhag would leave them, which `choosePreset` saves,
  and whether Custom has rules she changed, in use or waiting.
- `calendarView`, `changeCalendarView`: what the calendar shows (`CalendarView`), kept on the phone. A screen hands over
  the change, not its result, so two quick taps both count.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/CalendarModel.kt` _(selected)_

- `CalendarModel`: the calendar this phone holds as the engine answers about it. Today, a day's card, a month and the
  rest are read from it.
- `DayState`, `bedikosAhead`: what a day's card shows, and whether its bedikah may not begin yet, so that none of its
  bedikos can be checked off.
- `snapshot`, `snapshotOf`: the engine's answer for the calendar's place, kept while nothing it depends on changes, and
  one for another place or other entries. Every part asks the engine through these, never with a run of its own.
- `place`, `placesLeft`: where the calendar's times are worked out for: where this phone is (`locations.place`), or
  while it shows another phone's calendar, the city of its latest entry; and the places left on the way there, kept as
  this phone moves (`left`), for an onah of that trip.
- `usualTime`, `entryDay`: the time a hefsek or mikvah of a day is saved at (they have no time row), and the engine's
  `entryDate` of an entry, wherever its day is named (a mikvah entered the morning after is last night's). The first
  is the entry part's and the tests', so it is `internal` and not fenced.
- `mikvahNights`: the nights a mikvah entered now can be of at a place (`Snapshot.mikvahNights`), without the entry
  being changed (`entriesBut`).
- `wholeMillisUp`: a moment rounded up to the milliseconds the store keeps, as every time the engine chooses for a
  hefsek or mikvah is.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/SavesModel.kt` _(selected)_

- `SavesModel`, `confirming`, `confirmed`: the entries saved and waiting for the window that confirms them, kept per
  phone until she answers it. Every save goes through `saved`, which writes the entries and adds them in one
  transaction; any other write to the entries ends in `entriesChanged`, and a deletion in `deleted`.
- `timeOf`: the moment the app gives an entry made late when she gave none (`AppTime`).
- `correctPlace`, `confirmingIsForNow`: moves the entries the window shows to the city she was in, and whether they are
  of today, so their city is where she is.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/EntryModel.kt` _(selected)_

- `EntryModel`: the entry on the entry screen, from the press that opens it to its save. It holds the draft, edits,
  ticks and saves it, and keeps its page on the back stack exactly while it is open.
- `EntryDraft`: an entry being made, always with a place. `editing` is the saved entry it changes, as stored. `kinds`
  and `slots` are what a shailah and a bedikah of its moment can be.
- `asked`: what to ask her about when a new entry was (`WhenWasIt`); while it asks, nothing saves the draft. `saveOn`
  and `saveNow` are her answers that save it, of one of the days or at the press; `pickDate` and `pickClock` answer too.
- `types`, `hidden`: the type chips the draft offers, leaving out the types not offered now unless the entry is one.
- `isForNow`, `editConfirming`: whether a draft is of today, or she is still asked when it was, so its city is where she
  is; and Edit on the window that confirms a save, which opens its entry instead.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/SetupModel.kt` _(selected)_

- `SetupStep`, `askNew`: what the first run shows, numbered. Something to show every phone once after an update, or to
  ask again, goes last with the next number, and says in `applies` whom it is for. One for new phones only shares the
  number of the one after it.
- `whatsNew`, `sawWhatsNew`: what Today shows once after an update, which setup's questions wait for.
- `SetupModel`, `current`, `nextStep`, `stepBack`, `endSetup`, `progress`: the step on screen, on to the next, back, or
  out of the rest for good, only from the one on screen, and a question's place in the bar. `changeCity` opens the
  search over the city found, and `openMinhagGroup` a group's minhagim over the minhag question; `answered` runs what
  she answers on a step and closes one that is over another. From Welcome, `nextStep` may go on to a calendar from
  another phone, which asks less.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/SyncModel.kt` _(selected)_

- `SyncModel`, `syncs`, `sync`, `syncNow`, `syncing`, `share`, `lookForCalendar`, `lookAgain`, `stopSharing`,
  `removeNow`: every pairing, sync and stop of `AppModel.sharing` goes through these, so the open screens and the
  phone's reminders (`onSynced`, given when the model is made) follow it. Where `syncs` is false a sync has nothing to
  do, and asks nothing. `syncInBackground` is the one no screen waits for, as a job.
- `sawNotReceived`: she read on the Sharing page that the other phone never got her calendar.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/PagesModel.kt` _(selected)_

- `PagesModel`, `stack`, `open`, `back`: the app's back stack and everything that opens or closes a page on it.
- `nothingOver`: whether a tab has no page open over it, when it may show a sheet of its own.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/RecordsModel.kt` _(selected)_

- `RecordsModel`: past periods added at once, what she deleted, and a sealed copy made or restored.
- `reportedApp`: 40seah as a problem report names it, with the address reports go to.
- `report`: a tester's full report as of now.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/BedikosModel.kt` _(selected)_

- `BedikosModel`, `checkOff`: the seven days' bedikos: the week so far, a tick checked off (the reminder's Done button
  too), saved as of now or, once none counts for that day, at its usual time, and her answer about a day with none.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/ShailahsModel.kt` _(selected)_

- `ShailahsModel`: the shailahs still waiting for an answer, one answered at once, and what Today would show after. `old`
  and `stillWaiting`: the one from before an update that Today asks about once.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/UpdateCheckModel.kt`

- `UpdateCheckModel`, `ChangedEntry`: the entries an update counts for another day. `waiting` lists those she
  has not seen to and `sawTo` takes one off; `keepDays` keeps today's days for the next update to compare with.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/RemindersModel.kt` _(selected)_

- `RemindersModel`, `schedule`: what each phone sets its reminders from, and when it asks her to open the app.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/SettingsSearch.kt`

- `searchableSettings`: every setting the search on Settings can find, read from the lists the pages are drawn from
  (`CardKind`, `ReminderKind`, the times, the rules), with the card a tap opens. A new card, rule, time or reminder is
  found with no change here; `search_<card>` adds other words for a card.
- `settingsFound`: what a query finds among them, which are listed only once something is typed.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/RavQuestions.kt` _(selected)_

- `RavQuestionsPage`: her rav's answers, and above them the questions he is asked each time that have come up. Settings
  has it only while there is an answer.
- `ravChangedMark`: "Changed by your rav's answer", where his answer changed a question's rule.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/MekorosPages.kt`

- `MekorosFront`, `MekorosGroupPage`, `MekorosMinhagPage`, `MekorosTopicPage`, `HalachaPage`: the pages of Help,
  Mekoros. A new rule or preset is on them with no change here. A text is one entry in `mekoros.xml`, in English and
  Hebrew: `mekoros_<rule>_what`, `_<preset>` or `_other`, or `mekoros_minhag_<preset>`.
- `MekorosMark`: the question mark at the top of a settings page, where `Card.mekoros` has a page for it.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/HowTo.kt`

- `HowToGroup`, `HowTo`: the pages under Help, FAQ, and their headings, each with the tab and the cards it leads
  to. A new page is one entry and its strings, found by name.
- `HowToList`, `HowToPage`: the list of the pages, and one page.
- `ShownRow`: a row that only tells something, read aloud as one, such as a step or what a color means.
- `TermsList`: Help, Terms: every term, each opening its explanation.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/App.kt`

- `App`: the whole app: the lock, setup, "Where are you?" or the pages.
- `AppPages`: a model's pages over one another, as the app and the tour's pictures both show them.
- `RefusedDialog`: the window after a tap that would change another phone's calendar.
- `lineAction`: what a tap on one of Today's lines does, such as opening the shailah that waits.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/tour/Tour.kt`

- `Tour`, `TourPage`: the tour, and its pages, each with its title, its sentence, the calendar it starts on and what the
  finger does on it. A new page is one entry and its strings. A phone that shows another's calendar has no
  page on recording.
- `PictureOf`, `TourPicture`, `TourNames`: a page's picture, on a calendar opened for it or on one of a test's own, and
  the names its finger looks for.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/tour/TourCalendar.kt`

- `TourCalendar`: the app's model over a made-up calendar in memory, at a clock the tour moves.
- `AFTERNOON`: when what is made up happens, where the hour does not matter.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/tour/Tour.kt`

- `Tour`, `TourPage`, `Played`: the zmanim app's tour and its pages: what each says, and the moment and the taps it plays.
- `PictureOf`, `TourPicture`: a page's picture, on a `TourDay` opened for it or on one of a test's own.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/tour/TourDay.kt`

- `TourDay`: the zmanim app's model over a made-up day in memory, at a clock that stands still.
- `TourCompass`: a phone's compass that points where it is turned, for the tour and the tests.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/tour/WidgetPictures.kt`

- `WidgetPictures`: the phone's own pictures of the home screen widgets, as large as fits.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/Page.kt`

- `Page`, `Home`, `Setting`, `Entry`, `ShailahList`, `BedikahWeek`: each page the app's back stack
  (`PagesModel.stack`) holds. A new page is one case here, pushed by the model and drawn in `App`'s `PageContent`; it
  gets Back, saved state and its motion from Navigation 3.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/Platform.kt`

- `Platform`, `NoPlatform`: everything 40seah asks of the phone, and a phone that supplies nothing (desktop, tests). A
  screen takes the one part it uses, not `Platform`.
- `PhoneBackup`, `PhoneFiles`, `PhoneScanner`, `PhoneLock`, `PhoneIcon`: the parts only 40seah uses. The rest are
  `PhoneLocator`, `PhoneDisplay`, `PhoneLanguage`, `PhoneReminders` and `PhoneApp`.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/Tab.kt` _(selected)_

- `Tab`, `label`, `icon`: the four tabs, each with its name and icon.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/HomeIcon.kt`

- `HomeIcon`: the icons she can pick for the app, each with its name, its drawing and what the phone knows it by. A new
  one is a value here and what docs/rules/app-shells.md says.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/PhoneSettings.kt`

- `Flag`, `PhoneValue`: what 40seah keeps on this phone for itself, on/off or more. A new one is one entry, and its key
  in `PhoneSettingsTest`.
- `read`: a `PhoneValue`'s row through its codec, or null when there is none or this version cannot read it.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/Offer.kt`

- `Offer`: what Today can offer her on its top card, with its texts and its `Flag`. `AppModel.offer` picks one,
  `take` and `dismiss` answer it, and `OfferCard` draws it.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/Reminders.kt` _(selected)_

- `ReminderKind`, `title`, `leadTitle`, `card`: each kind of reminder. It carries its stored keys, its default lead time,
  its switch and lead titles, and the card that has its switch. `startsOn` and `START_OFF`: which are on, or off, until
  she says otherwise.
- `NotificationPrefs`, `on`, `allOff`, `lead`, `turned`, `withLead`: which kinds are on, if any, and how long before.
- `bedikahAt`, `morningBedikahAt`: when a day's bedikah is due, and her morning time for one; the second of two goes before
  sunset by the bedikah lead.
- `ReminderSchedule`: what `Reminders.schedule` gives: the reminders ahead for the phone to send, and those already
  due whose subject is not over yet (each `Reminder`'s `ends`), for Today's notifications card. `Reminders.schedule`
  turns the engine's `occasions` into notifications by her settings; it decides no time of its own.
- `ReminderSpan`: how many days ahead each phone is given its reminders, and at most how many.
- `BackupReminders`, `Reminders.backups`: why a phone may stop the reminders while the app goes unopened, and when each
  asks her to open it.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/ToConfirm.kt`

- `Waiting`, `AppTime`, `TimeChoice`: the entries of one save waiting to be confirmed, and the day and way the app chose
  an entry's time by, so another city gets its own time.
- `ToConfirmCodec`, `encode`, `decode`: the stored row of those saves, under fixed keys.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/KeptDays.kt`

- `KeptDays`: the day each entry counts for by one version's answers, and the changed ones that wait.
- `KeptDaysCodec`, `encode`, `decode`: their stored row.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/PlacesLeftCodec.kt`

- `PlacesLeftCodec`, `encode`, `decode`: the stored row of the places she left.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/RavQuestions.kt` _(selected)_

- `ownCard`: the card that changes a rule, null outside Custom and for a rule `setByRav`.
- `changedByRav`, `setByRav`: whether his answer to a question changed its rule, and whether an answer of his, not
  Custom's page, sets a rule.
- `askedAbout`: the day a line on Today asks her whether she checked on, which a tap opens the question for.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/Minhag.kt`

- `editedFromBase`: whether Custom has her own edits, her rav's answers left out.
- `isMoot`: whether a rule does nothing under a minhag, as another decides there.
- `MinhagChange`: the times and rules that differ between two settings, such as before and after a switch of minhag,
  with her own times that are lost and whether her rules are kept under Custom. A moot rule is left out.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/Mekoros.kt`

- `psakim`, `Psak`, `Holder`: the rulings on a halacha, each with the minhagim that hold it, read from the presets, and
  which one is hers.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/Bedikos.kt` _(selected)_

- `BedikahTick`, `TickState`, `BedikahDay`: a bedikah to check off, whether it is done or asked about, and a day
  of them.
- `DAY_SLOTS`: a day's two bedikos, morning and before sunset.
- `bedikahTicks`: the ticks of some slots, from the entries that fill them; a slot listed twice takes its entries in
  turn. Given the engine's word on each, it marks one checked off too late or too early for its day.
- `handledBedikos`: the bedikos checked off or asked about, by the engine's day of each, which need no reminder.

### `calendar-ui/src/commonMain/kotlin/app/fortyseah/calendar/ui/model/WeekLines.kt` _(selected)_

- `WeekLines`, `TimeFit`, `DayRoom`: the lines a month's weeks have, and what gives way where the room is short: how
  large the text and a time are, and where a day's dates and marks go.

### `calendar-ui/src/commonMain/kotlin/app/fortyseah/calendar/ui/model/CalendarGrid.kt` _(selected)_

- `spanGrid`: a month as the calendar draws it, `MonthGrid`, from what an app says of each day: its kind, when Shabbos or
  Yom Tov begins or ends on it, and what the app adds, kept in the `DayCell`'s `own`.
- `holidayMarks`, `HolidayMark`: each day's holiday mark in a week, a picture or a line.
- `monthAt`: the days of the month an offset from today's, civil or Hebrew. The calendar counts its pages with it, and
  asks the app for the month over those days.

### `calendar-ui/src/commonMain/kotlin/app/fortyseah/calendar/ui/model/CalendarView.kt`

- `CalendarView`: what the calendar shows: Hebrew months or civil ones, the other dates, the holidays. `calendarTapped`
  and `holidaysTapped` say what a tap on each icon of the pull-down leads to. Draw `holidaysShown`, which has no times
  beside the other dates.
- `HolidayLevel`: what the calendar adds for holidays: nothing, their pictures, or the times too.
- `calendarView`: the same as kept on the phone, on any `StoredSettings`. In 40seah's screens, read it with
  `rememberCalendarView`.
- `CalendarViewSetting`: the settings `calendarView` reads and writes. A new one is one entry, its value in
  `CalendarView`, read and written there, and its key in `PhoneSettingsTest`.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/CalendarTints.kt` _(selected)_

- `Tint`, `keyName`, `rgb`, `outline`, `of`, `tint`: the calendar's tints, in the order they happen, each with its name
  in the key and its color in a palette, and the line around one too pale without it; the tint of each kind of
  separation, and of an engine `Shade`.
- `tintedGrid`: a month of the shared calendar, each day with what the engine's `Snapshot` says of it.
- `bandEnds`: where a tint's band is rounded in a week.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/model/ZmanimList.kt` _(selected)_

- `title`: the name of a `Zman` or a `LuachZman`; a `LuachZman`'s is named by its zmanim table row (`zman_dawn`).
- `ZmanRow`, `How`: one row of the Zmanim tab, its time to the minute, with how it is found for the quiet line
  under it.
- `howOf`: how a zman is found at a place by a clock, such as at sea level or from a height.
- `ZmanimDay`: one day of the Zmanim tab, as the page shows it.
- `zmanimDay`: a day of the Zmanim tab at a place, by the time rules, with the luach times when all are shown and any
  rows of the app's own.
- `keyRows`: a day card's three times.
- `nextZman`: the next time to come.
- `rowsNow`: the rows of today's page, with what is left of the night before after 12 AM, and tomorrow's first once
  today's are over, so one is always next.
- `timeLeft`: how long is left until a row's time.

### `design/src/commonMain/kotlin/app/fortyseah/design/phone/PhoneDisplay.kt`

- `PhoneDisplay`: the phone's settings that every screen follows, filled in by `AndroidDisplay` and `IosDisplay`. In a
  screen, `LocalUses24HourClock` carries the clock; a notification asks `uses24HourClock` directly.

### `design/src/commonMain/kotlin/app/fortyseah/design/phone/PhoneLanguage.kt`

- `PhoneLanguage`: the app's language as the phone keeps it, filled in by `AndroidLanguage` and `IosLanguage`.

### `design/src/androidMain/kotlin/app/fortyseah/design/phone/PermissionPrompt.kt`

- `PermissionPrompt`: asks for one Android permission, or opens a page of Settings once Android no longer prompts.
- `appPage`: the app's own page in Android's Settings.
- `openFirst`: opens the first of some pages of the phone that it has.

### `design/src/iosMain/kotlin/app/fortyseah/design/phone/OpenSettings.kt`

- `openSettings`: opens one of the app's pages in the iPhone's Settings.

### `design/src/commonMain/kotlin/app/fortyseah/design/model/Progress.kt`

- `Progress`: which step of how many a page is, for the bar of a `StepPage`.

### `design/src/commonMain/kotlin/app/fortyseah/design/model/Palette.kt` _(selected)_

- `Palette`: the colors every screen is built from, light and dark.
  - `of`: the dark palette or the light one.
  - `accent`, `onAccent`: the theme's main color and the text on it.
  - `picture`, `onPicture`: a step's picture and what is drawn on it, and its bar's parts to come and done.
  - `accentText`: the accent as text on the page or a card, lighter on the dark page so it reads.
  - `problem`: the dot on an icon when something is wrong, and a compass's north.
  - `warning`: the triangle beside the title of a window she has to act on, such as `TravelDialog`, and in
    a drawing what stands out beside the accent.
  - `shadowUnder`: the color of a shadow under a fill, the fill itself on the light page and black on the dark.
  - `sheen`: how much lighter a calendar tint is at its top: some on the light page, none on the dark.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/theme/LuachPalette.kt`

- `luachPalette`: the zmanim app's colors, light and dark, where 40seah's are `Palette.of`. The home screen widgets'
  `colors.xml` in `zmanimApp` repeats those that turn dark with the phone, and `LuachPaletteTest` holds it to them.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/theme/SkyColors.kt`

- `SKY`, `SkyColors`: the ground, text and caution of the banner and the widgets at each part of the day.
- `SkyInk`: the colors of what is written on a sky, of what has passed there, and of a chip, from `SkyColors.inks`.
- `SkyLight`: what shines alike by day and by night.
  - `SUN`, `MOON`, `MOON_SHADE`, `STAR`, `FLAME`: its colors.
- `CAUTION_CHIP`, `ON_CAUTION_CHIP`: the chip of a zman that is over by his shita alone, on any sky.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/StatusColors.kt` _(selected)_

- `StatusColors`, `status`: 40seah's own colors (the entry types' fills, the ring, the status word, the calendar's
  tints) and the set that goes with a palette, as `LocalPalette.current.status`.
  - `fillColors`, `FillColors`: an entry type's color and the text on it, together.
  - `tone`: a status's ring, track, word and glow colors, and the round button's `face` where the status has its
    own, as permitted's quiet one.

## Shared screen parts

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/SettingsScreen.kt` _(selected)_

- `CardRow`: the row to a setting's card, with the card's own title and icon.
- `CardRows`: such rows, each opening its card, in a section of their own or beside other rows.
- `FullRuleName`: a rule's full name under a page titled with its short one, where it says more.
- `RulesByTopic`, `RuleRow`: rules under their topics' headings, and one with its value, both in their short names, on
  Custom's page and on a minhag's page of Mekoros.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/MinhagPages.kt` _(selected)_

- `MinhagChoices`: the testing notice, a row for each group of minhagim and Custom; the Minhag page and the first run's
  Minhag step show the same.
- `MinhagimOf`: the minhagim of one group to pick from, for hers, for the one Custom is based on, and in setup.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/calendar/DayCard.kt` _(selected)_

- `DayTimes`: a day's sunrise, sunset and nightfall in its place, and whether they are only approximate there; the day
  card and the first run's city page show the same.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/calendar/CalendarTints.kt`

- `rememberTints`: draws a day's tints, hatch and little ring behind its square, for the shared calendar's `behind`.
- `TintKey`: what each tint means, under the weeks.
- `Swatch`, `TintSwatch`, `tintName`: a small sample of what the squares show, for a key, one drawn as a tint is, and
  the tint's name beside it.
- `drawHatch`: the hatch over a day whose shailah waits, on whatever is drawn.
- `drawNotClean`: the little ring of a day whose bedikah was not clean, around the point it is given.

### `calendar-ui/src/commonMain/kotlin/app/fortyseah/calendar/ui/CalendarScreen.kt` _(selected)_

- `CalendarScreen`: the month calendar, for any app: the app draws its own `behind` each day, and its `legend` under
  the weeks.
- `Weekdays`: the names of the days over the calendar's weeks.
- `GRID_FONT_SCALE`: the most the phone's font size enlarges the month.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/today/TodayScreen.kt` _(selected)_

- `StatusWord`: Today's word, apart or permitted, with its mark for a question for her rav.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/today/OfferCard.kt`

- `AnswerCard`: a card that asks something, a title and a text over buttons that wrap.
- `TopCard`: the one card at the top of Today, an `AnswerCard`; `App` picks which shows.
- `CardAnswer`: a button that answers either, beside the plain one that puts it off.
- `OfferCard`: an `Offer` on it, to take or leave.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/today/OldShailahCard.kt`

- `OldShailahCard`: the `TopCard` that asks for the answer to a shailah from before an update.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/today/ChangedEntriesCard.kt`

- `ChangedEntriesCard`, `ChangedEntryList`: the `TopCard` that says an update counts entries for another day, and the
  list it opens, each with its day before and now, to fix or leave.

### `calendar-ui/src/commonMain/kotlin/app/fortyseah/calendar/ui/DaySquare.kt` _(selected)_

- `Weeks`: weeks of the calendar's day squares, tapped as the calendar's are, or a picture of them with no tap. What
  they show gives way to their height, by the rules in `model/WeekLines.kt`.
- `DayDrawing`: what an app draws behind a day, given its `DayCell`, whether the week starts or ends
  there, and the `DayRoom` its lines leave.
- `weekLines`, `normalText`: how high a week's lines are and how wide its widest time, at a text size; and the phone's
  normal one.
- `WeeksSide`, `dayWidth`: the margin at either side of the weeks, and how wide that leaves a day.

### `calendar-ui/src/commonMain/kotlin/app/fortyseah/calendar/ui/DayFrame.kt`

- `DayFrame`: the frame of a tapped day's card: its dates and holiday, a line and a button of the app's, and the swipe
  to another day. 40seah's `DayCard` is built on it.

### `calendar-ui/src/commonMain/kotlin/app/fortyseah/calendar/ui/CalendarSettings.kt`

- `CalendarChoices`: the Calendar card of Settings.
- `calendarName`: "Hebrew months" or "Gregorian months".

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/NotificationCards.kt` _(selected)_

- `ReminderSwitch`: one kind of reminder, with its switch and times; the Notifications and Bedikos cards draw it.
  `MorningBedikahTime` (`BedikosCard.kt`): her time for one.
- `ReminderAccess`: `shell`'s `ReminderPermissions` in 40seah's words, and what a locked phone shows of reminders; the
  Notifications card and the first run's Reminders step show the same.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/WherePage.kt`

- `WhereChoices`: `LocationChoices` from what the app knows, for "Where are you?" in Settings, on the first run and
  whenever no location is known, for an entry's place and for the Zmanim tab's other city.
- `EntryPlacePage`: `WhereChoices` for one entry, from the entry screen or the confirmation window: "Where are you?",
  or "Where were you?" for an earlier day.
- `rememberLocationOff`: whether the phone offers location and it is not allowed.
- `LocationRow`, `rowTitle`: the location kept, titled by whether she picked it or the phone found it.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/settings/LockAndBackup.kt` _(selected)_

- `backupLastText`: when backup last ran, as text.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/entry/ShailahScreen.kt` _(selected)_

- `answerEffect`: what a shailah's answer would change, as lines of text.
- `askAnswer`: asks first, with those lines and its date, before a shailah is answered outside its own page.
- `ShailahPill`: a slate `Chip` for a shailah, with an optional `LineIcon`.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/today/Bedikos.kt` _(selected)_

- `BedikahChip`: one bedikah tick, on Today and in the week of bedikos.
- `tickValue`: where a tick stands, beside its name, on a chip or a day card's row.
- `BedikahWeekScreen`: the seven days' bedikos, to check off a missed one or ask about one.
- `MissingBedikahDialog`: asks whether she checked on a day of the seven days with no bedikah recorded.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/ZmanimScreen.kt` _(selected)_

- `ZmanRows`, `ZmanLine`: a list of named times, the next one in full ink, and one row of it, for an app that puts
  something else in it: another value, a mark or a note.
- `DayPages`: the frame of both apps' Zmanim tab: a pull-down of icons, the place, and a page a day under its date, with
  the way back to today. Each app passes its own icons and what is on a day's page.
- `rememberDayPager`, `GoToDay`: the pages of days counted from today, and the date picker's icon that moves them.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/ZmanSheetPage.kt` _(selected)_

- `ZmanSheetPage`: the sheet of one zman: its time by the user's shita and by the others, and how it moved since the day
  before. What opens the setting of the user's own, and what an app adds at its foot, are passed in.
- `OtherShitos`: a zman's shitos that are not the usual ones, folded under how many there are.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/ZmanimSettings.kt` _(selected)_

The Zmanim settings page. It only shows: the app that hosts it saves each change and adds its own notes.

- `ZmanimSettingsPage`: the calendar's times, then a row or switch for each luach time the app offers.
- `ZmanimCard`, `zmanimCardTitle`: the card a row opens, by its zmanim table key, and its title. Candle lighting's shows
  the time of this Friday, or says what it is given.
- `CalendarTimeRows`: a row for each of the calendar's times with its value; the Custom page uses it too.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/place/LocationChoices.kt`

- `LocationChoices`: the one page body that picks a place: the advice to allow location, the place to go back to, the
  phone's place, the search and recent places. Never build another; a page that asks for a city shows this one.
- `Location`, `LocationSource`: a place kept as where she is, and whether she chose it or the phone found it, with the
  title and the `setting` of each.
- `placeName`: a place's name, or "Current location" while it has none.
- `placeLabel`: the same, but a place with no name shows its coordinates unless it is the one passed as `current`.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/place/PlaceQuestion.kt`

- `PlaceQuestion`: the first run's "Where are you?", around the app's `LocationChoices`.
- `PlaceAnswer`: the place found, with some of its times to check it by, and a way to change it.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/place/LocationKeeper.kt`

- `LocationKeeper`, `LocationRules`: the one location an app keeps on the phone, and what the app adds to it.
  `location` and `place` are what is kept, `followsPhone` whether they go by the phone, and `needed` says that she has
  to be asked. An app calls `onReturn` when it comes to the front.
- `foundPlace`, `chooseDefaultPlace`: the phone found her, or she picked a place. `timesFound` counts the phone's
  reports and `lastFound` is the last, even one not taken.
- `travel`, `checkTravel`, `stayedInPlace`, `sawTravel`: what the travel window shows, and her answers to it: asks
  where she is when the phone's clock is another than her place's, or tells her that a found place is on another clock.
- `placeLookup`, `search`: which service searches places, and a search through it with the city list behind it.
- `askedPhone`: whether the phone's prompt for location was shown before.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/place/PlaceSetting.kt`

- `PlaceSetting`: what `LocationKeeper` keeps on the phone. A new one is one entry, and its key in `PhoneSettingsTest`.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/place/PhoneLocator.kt`

- `PhoneLocator`: what a phone does for finding her place, filled in by `AndroidLocator` and `IosLocator`.
- `locationOff`: whether the phone could find her and is not allowed to, asked now or as a screen read it.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/place/Travel.kt`

- `Travel`, `Ask`, `Moved`: what the travel window says, a question or news.
- `zoneCity`: the city a time zone is named for, "New York".

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/place/TravelDialog.kt`

- `TravelDialog`: the window for a `Travel`.
- `CheckTravel`: when to ask: after the phone had time to find her, and as places come in.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/place/BundledPlaces.kt`

- `BundledPlaces`, `service`: the city list that ships in the app, read once. Never read the file another way. Its
  `heightAt` is the height of the nearest town.

### `zmanim-ui/src/commonMain/kotlin/app/fortyseah/zmanim/ui/place/FindingLocator.kt`

- `FindingLocator`: what `AndroidLocator` and `IosLocator` do alike: `requestLocation`, the time zone, and `onReturn`,
  which an app calls when it comes to the front. Each adds how it finds her and asks for the permission.
- `publish`: turns a location fix into a place, the latest fix winning; a fix near the known place reports it again.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/widget/Faces.kt`

- `faces`, `Faces`: all that the zmanim app's home screen widgets say at a moment, from an `AtAGlance`, with the app's
  own names of the zmanim. It draws nothing, so it can be read with no screen open.
- `NextFace`, `DayFace`, `DayRow`, `RestFace`, `FaceRest`, `FaceLine`: what each of them says, in their parts.
- `noPlaceFace`, `NoPlaceFace`: what every widget says before he chose a city.

### `luach-ui/src/commonMain/kotlin/app/fortyseah/luach/ui/widget/FacePictures.kt`

- `skyPicture`: the sky of a `Today`, with the banner's arc if it has a place, as a picture for a widget.
- `iconPicture`: a `LineIcon` in white as a picture, to be tinted where it is shown.

### `zmanimApp/src/main/kotlin/app/fortyseah/zmanim/android/widget/Composed.kt`

- `composed`: what a composable gives, read once with no screen open, such as `faces`. For Android's own drawing, which
  no screen shows; a test on the JVM has `:screenkit`'s `read`.

## Places, zmanim, engine and storage

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Dates.kt`

- `utcDate`: the date an instant falls on in UTC, for a file's name or a date picker.
- `instantIn`: when clocks in a time zone show a local date and time, and what a time that they skip or show twice
  means. Use it rather than kotlinx-datetime's `toInstant`, which asks for that at every call.
- `plusDays`: a date some days later or earlier.
- `weekdayTells`: whether a date ahead is told by its weekday alone, or, from a week on, needs its date beside it.
- `dayOfNightAfter`, `eveningBefore`: the civil date of the Hebrew day whose night begins on a civil evening, and the
  evening on which a Hebrew day's night begins.
- `dayNumberOn`, `dayNumbered`: the number a date has in a count that starts with this day as day 1, and the date
  that has a number. Halacha counts both days: count forward with these, never with a +1 or -1 of your own.
- `plusHebrewMonths`, `plusHebrewYears`: the same Hebrew day some Hebrew months later, a 30th on the 29th once a month
  had none, or some full years later. Halacha never counts civil months.
- `civilDays`: the span of one or more civil days. For the start of one day, use `atStartOfDayIn` from
  kotlinx-datetime.
- `hebrewMonthDays`: the civil days of the Hebrew month a date falls in.

### `places/src/commonMain/kotlin/app/fortyseah/places/Place.kt` _(selected)_

- `dateOf`: the calendar date an instant falls on at a place, such as the date an entry was made on where it was
  made. Use it rather than converting the instant by hand.
- `onAnotherClock`: whether a time zone and a place show another time at a moment, which makes a move a trip.
- `inIsrael`: whether a place is in Israel, for one-day Yom Tov and Ateret Torah's zmanim.
- `LATITUDES`, `LONGITUDES` (internal to places): the degrees a place's coordinates lie in, for `Place`, the city
  list's file and its grid.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/EngineOnly.kt`

- `EngineOnly`: marks the calculators' raw parts (the timeline, the status, the rule functions such as `classify`). Only
  the modules `fortyseah.calculators` lists opt in, with every module's tests; screens read `Engine.snapshot`.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/HalachicClock.kt` _(selected)_

- `HalachicClock`: day boundaries, onahs, Hebrew dates, Shabbos and Yom Tov; `calendarDayOfNightAfter`, the facts of
  the Hebrew day whose night begins on a civil evening; `lightsCandlesBeforeSunsetOn` and `restDayEndingOn`, whether
  candles are lit before sunset on an evening, and the Shabbos or Yom Tov that ends on it; `yomTovOnOneSideOnly`,
  whether a date is Yom Tov in Israel or abroad but not both; `weekdayBy`, the last weekday up to a date; `restTimeOn`,
  the `RestTime` when candles are lit before sunset on a date, or Shabbos or Yom Tov ends on it; `sunDay`, below.
- `PlaceHeight`, `heightOf`: the height of the one place that a clock shows netz and shkiah from, the zmanim app's
  alone, and `mayGoByHeight`, whether a place may at all. `DayZmanim`'s `seenSunrise` and `seenSunset` are as they are
  told; a zman is counted from `sunrise` and `sunset`.
- `dawnForTheDay`: dawn for what has to be done by day, the later one where the rules have the earlier.
- `seasonalMinutesAfterSunset`: so many seasonal minutes after sunset; null where the sun does not set.
- `DayBoundaries`: a day's times, `havdalah` among them, each filled in where the sun gives none, with `midday` and
  `rabbeinuTamBeinHashmashos`; `isBeinHashmashos` and `isRabbeinuTamBeinHashmashos`.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Zmanim.kt` _(selected)_

- `CalendarDay`: what kind of day a date is, read from KosherKotlin's `JewishCalendar`: its Hebrew date, holiday, parsha
  and names. On screen, use `holidayText` and `parshaText`. Whether candles are lit before sunset or a rest day ends on
  an evening is `HalachicClock`'s `lightsCandlesBeforeSunsetOn` and `restDayEndingOn`. A fast (`isFast`), the `Omer`,
  Chanukah (`dayOfChanukah`), Shabbos Mevorchim with the `comingMolad`, Vesein Tal Umatar and the day's learning
  (`reading`) are here too; from when until when is below.
- `DayZmanim.endsAtNightfall`: whether havdalah is at tzeis that day. Nothing else compares the two.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Observances.kt`

- `HalachicClock.luachBySun`: the luach times of a day by what the sun does, as the zmanim app shows them.
- `HalachicClock.fastOn`, `omerCountedOn`, `chanukahLitOn`, `kiddushLevanaIn`: from when until when a fast is kept, the
  Omer is counted and Kiddush Levana is said, and when Chanukah candles are lit, by the shitos given.
- `HalachicClock.monthOfKiddushLevana`, `kiddushLevanaAt`: the Hebrew month whose Kiddush Levana begins or ends on a day
  by one shita, and when that is by another, which can be on another day.
- `HalachicClock.dawnOn`: dawn on a day by the shita given, when a fast begins.
- `HalachicClock.nightEndOf`: when a night ends: at dawn, or at sunrise where dawn is before nightfall.
- `HalachicClock.morningOf`: that dawn by the shita given, also where the sun does not rise and it has no time.
- `tzeisBySun`: tzeis on a day by any one of `TZEIS_SHITOS`, as `luachBySun` has the luach times.
- `ToldSpan`: such a span, each end to the minute on its strict side.
- `ChanukahLighting`: the times the candles can be lit by on a weekday.
- `CHAZON_ISH_MINUTES`: how long after sunset one of them is.
- `ChanukahCandles`, `ChanukahEvening`: one night's candles: when, and whether Shabbos or his choice sets the time.
- `dawnOf`: the shita dawn goes by in the user's own shitos, the luach's first while it is off.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/SunDay.kt`

- `SunDay`, `SunKind`: what the sun does on a day at a place, and the times to go by where it does not set, rise or go
  down far enough, from `HalachicClock.sunDay`. 40seah still counts by `boundaries`. `reaches` says whether a
  time is found by its measure, and not another's in its place.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/HebrewDate.kt`

- `monthLength`: the days in a KosherKotlin `HebrewLocalDate`'s month that year (29 or 30). Hebrew dates, months
  and parshiyos are KosherKotlin's own types.
- `hebrewDate`: the Hebrew date whose daytime falls on a civil day, with no place needed.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/TimeRules.kt` _(selected)_

- `encodeTwilight`, `decodeTwilight`: a twilight's stored form, "minutes:72", "degrees:8.5" or "shita:8.5-degrees".
- `validOrNull`: a stored or typed value read, or null when it does not parse or fit (an `IllegalArgumentException`).
- `measure`: how a twilight is measured, for its label.
- `roundToTenth`, `STEPS_PER_DEGREE`: a number to a tenth, as fine as a degree setting goes, and the steps in a degree.
- `RABBEINU_TAM_MINUTES`: Rabbeinu Tam's minutes from sunset to nightfall.
- `TimeRules.candleLighting`: the time of candle lighting for a sunset.
- `TimeRules.havdalah`: the end of Shabbos and Yom Tov where a preset has one after nightfall; its time is
  `DayBoundaries.havdalah`, `RestWindow.end` or `restTimeOn`, never `nightfall`.
- `Dawn`: dawn by the sun's depression or as a part of the day, with its fallback minutes, as `TimeRules.dawn`; set by
  each preset, not by the zmanim table.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Luach.kt`

- `only`: the shita of a time that has one alone, a switch among the settings and not a card.
- `LuachZman`, `Shita`, `shitos`, `measure`: the luach times, which are only shown, each
  with the side it is rounded to, its common shitos from KosherKotlin and how each is measured. A new time or shita is one
  entry here and its strings. Which an app has, and which are on to start, is its own list (`OFFERED_SHITOS` and
  `STARTING_SHITOS` in 40seah, a `ZmanimPreset` in the zmanim app).
- `ShitaWarning`: what the library warns of in a shita, or in a twilight by one (`TwilightRule.warning`).
- `Measure`: degrees, minutes, whose day it goes by and the rest, for a shita's label.
- `FIRST_DAWN`, `SEASONAL_DAWN`: the luach's dawns of 16.1° and of a tenth of the day before sunrise, which
  `Dawn.DEGREES_16_1` and `Dawn.SEASONAL_MINUTES_72` read too.
- `LuachTime`: one luach time on a day, to the minute; `HalachicClock.luach` gives them, and leaves out one that does not
  come that day, such as the last time to eat chametz.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/LibraryShitos.kt`

- `library`, `TZEIS_SHITOS`, `ShitaList`: every shita KosherKotlin has for a luach time, but chatzos, and for tzeis, the
  common ones and the others. `LibraryShitosTest` checks that none is missing.
- `Authority`: whose shita a time is, where the library tells it by a name.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/ZmanimPreset.kt`

- `ZmanimPreset`: whose shitos the zmanim app goes by, a list that says only what differs from the Gra's, and the
  `MinhagGroup` it is listed in. `ALL` has them in their order, `of` reads a stored one, and
  `BAAL_HATANYA` is what 40seah's Chabad preset reads too.
- `common`, `allShitos`: the shitos of a zman worth listing first, the library's common ones and every preset's, and
  every one there is.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Tile.kt`

- `Tile`, `DayZman`, `Widget`: what can stand on Today: a zman, a `Zman` or a `LuachZman`, a `Limud`, or something else
  of the day's. A new widget is one entry, its fact in `HalachicClock.today` and its name in `tileName`. `isOccasional`
  is a zman that comes on some days only.
- `TileGroup`: the groups they are added from.
- `PlacedTile`: a tile the user has, pinned or following the day.
- `StartingToday`: how Today is until the user changes it.
  - `TILES`, `MAY_LEAD`: the tiles, and the zmanim that may take the banner.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Facing.kt`

- `Place.facing`, `Facing`, `FacingChoice`: which way one faces for davening there, by the user's choice: what
  there is to point out, `marks`, and the direction of each, `degreesOf`.
- `Line`, `Mark`, `Whereabouts`: how Yerushalayim's direction is worked out, what the compass points out, and whether a
  place is abroad, in Eretz Yisroel or in Yerushalayim.
- `CompassPoint`, `compassPoint`: the eight directions, each with its `degrees`, and the nearest one to so many degrees.
- `FULL_CIRCLE`: the degrees of a full turn.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Limud.kt`

- `Limud`: what many learn together, a piece a day: the dapim from KosherKotlin, the rest from limudim. A new
  one is one entry, with how its piece is read, and its name, `tile_` and its key. `CalendarDay.reading` has the day's.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Today.kt` _(selected)_

- `Today`, `TodayChoices`: everything the zmanim app's Today shows at a moment, by the user's choices, from
  `HalachicClock.today`. The page only draws it.
- `Matter`, `TileFact`: what a card of the banner, or a tile, is about. A new one is a class here.
- `ZmanFact`, `ZmanState`: a zman now: its time, how far it is, whether it has passed by the user's shita alone, and
  then which `OpenShita` it is still open by. `HalachicClock.zmanFacts` has any zman's.
- `Stretch`: a stretch of time and how much of it has passed. `placeOf` is where a moment stands in it.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/AtAGlance.kt`

- `AtAGlance`, `ComingRest`: what the zmanim app's home screen widgets show at a moment, from `HalachicClock.atAGlance`:
  Today's own answer, the zmanim before and after the one that leads, those of the user's tiles in the order of the day
  with the next of them, and the Shabbos or Yom Tov that is on or comes first. A widget only draws it.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/ZmanTimes.kt` _(selected)_

- `timesOf`: when a zman is on a day by each of some shitos, Kiddush Levana's too.
- `has`: whether a day has a zman, such as candle lighting or havdalah.
- `firstToEnd`: the first of some things to be over, such as cards by their deadline.
- `endOf`: when a `RestWindow` is over by the times the zmanim app shows, for its alerts and its widgets.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Alerts.kt`

- `HalachicClock.rings`: every time one alert rings after a moment, or all of them until another, with those that are
  due and not over: the only place that works it out, with Shabbos and Yom Tov left out.
- `Alert`, `AlertOf`, `ZMANIM`, `Ring`: an alert the user set, what it can be of, and one time it rings.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/ZmanSheet.kt` _(selected)_

- `ZmanSheet`, `zmanSheet`: a zman by the user's shita and by the others, in the order the sheet lists them.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/Rounding.kt`

Every time shown is a whole minute on its strict side, worked out here alone. Calculations and comparisons
keep the exact moment.

- `Zman`, `on`, `rounded`: the times every list of a day shows, each with its side: `Zman.NIGHTFALL.on(day)`, or
  `Zman.SUNSET.rounded(sunset)` where there is no `DayZmanim`. `CalendarTime` has those that can be set.
- `roundedEarlier`: for a time that ends something, a deadline or the start of what is kept.
- `roundedLater`: for a time that begins or permits something.
- `rounded`: a span, its start earlier and its end later. An onah has it as `told`.
- `upFrom`: a moment without what is over a whole unit, or the next unit when something was (`wholeMillisUp`).

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/ZmanimTable.kt`

- `CalendarTime`, `stored`, `read`, `measure`, `of`: the times the calendar counts by that can be set, each a row of the
  table, found by its key or by its `Zman`. A new one is one entry here and its strings; its value on screen is `measureText(time.measure(rules))`.
- `ZmanimTable`: where each time's choice is stored, one row per time under `zman.`, and only when it differs from
  the starting value, for the calendar's times her minhag's.
- `timeRules`, `rows`: the calendar's times from their rows over her minhag's, and back.
- `unlike`: the calendar's times that two have differently.
- `key`, `zmanOf`, `dayZmanOf`, `shitos`: a luach time's row, the zman of it and of any row, and the shitos it holds.

### `zmanim/src/commonMain/kotlin/app/fortyseah/zmanim/KosherZmanim.kt` _(selected)_

- `hebrewNumeral`: a number in Hebrew letters, with or without the geresh marks, as Hebrew dates write it (the
  thousands left out), from KosherKotlin's `HebrewDateFormatter`. On screen, use `hebrewNumber`, which follows the
  language.
- `parshaName`, `monthName`: a parsha's or a month's name in either language; on screen, `parshaText` and
  `hebrewMonthName`.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/rules/Timeline.kt` _(selected)_

- `EntryDay`: what an entry counts for, its date and its onah if it has one.
- `slot`: the onah a classified moment falls in, as an `OnahSlot` (with its `startDate`, the evening a night onah
  begins, and `OnahSlot.nightAfter` its reverse; `onahNumberOn` and `onahNumbered` count onahs with both ends).
- `Flag.ask`: a notice that raises a question for her rav, shown where he is asked it each time.
- `Reason.Kavua`, `ofKavua`: a reason that is a vest kavua's own onah, or that one or an onah kept before it
  (`Reason.Before`: Or Zarua and the bedikah's onah, each naming the reason it comes [of]).
- `enteredAhead`: whether an entry is a mikvah saved before its night, at its nightfall, on a `HalachicClock`.
- `fastsOn`, `tishaBavStays`: whether a night is of a fast, which is no mikvah night, and a Tisha B'Av put off from
  Shabbos that keeps it, by the setting. The mikvah night and the nights she is asked about both go by them.
- `hefsekDeadline`: sunset, or candle lighting on a day when candles for Shabbos or Yom Tov are lit before sunset,
  on a `HalachicClock`.
- `countNeedsBedikah`, `Cycle.bedikahDays`, `Cycle.bedikahDayNumber`: whether the count hangs on a day's bedikah, the
  days her bedikos are for (the seven and any counted as missed), and the number each is known by.
- `withoutBedikahOn`, `WithoutBedikah`, `madeUpFor`: what a missed day 1 or last day does to the seven days, by the
  setting, and whether a later bedikah made up for that last day.
- `keptOn`: the bedikos she is reminded of on a date. The status, the occasions and the snapshot all go
  through it.
- `BedikahDate`, `bedikahDate`, `bedikahDates`, `countedDays`, `uncountedDays`: the day of the seven days a bedikah is
  for, whether it came too late to count or before its bedikah may begin, every bedikah entry's day by id, and the days
  they count for or not. The calculator alone calls `bedikahDates`; everything else reads its result as
  `Timeline.bedikahDates`.
- `bedikahDeadline`, `bedikahEnd`: a day's deadline, its sunset, which is what she is told; and until when a bedikah of it
  counts after the fact, by the setting. `Timeline.firstDays`: the days that stood as day 1, for `bedikahEnd`.
- `missedBedikahDates`: the days she said she did not check on.
- `bedikahStart`: from when a day's bedikah counts, sunrise or dawn by the setting.
- `morningBedikahFrom`: from when the app reminds of the morning bedikah, sunrise in every minhag: its reminder and the
  time of one checked off are never sooner.
- `ravQuestions`: the questions for her rav that a timeline's notices raise, each once, up to a moment.
- `dayOf`, `dayInDoubt`: the Hebrew day a moment counts as in the days before the hefsek of a cycle (after a first
  sighting, the day before in early bein hashmashos, by the setting), the cycle's first day and Today's day then;
  and whether the day of a sighting then is in doubt, so that the later one counts. Never work out the day of a
  moment anywhere else.
- `dayInProgress`: the civil date of the day in progress at a moment: the calendar's at night, and by day the day's
  own, also where the sun sets after 12 AM. Today, the day a bedikah counts for and a hefsek's deadline go
  by it.
- `entryDate`, `meantDate`: the civil date an entry counts for (a hefsek the day `hefsekDate` gives, after sunset by
  her minhag; a mikvah the evening its night began), and the one she most likely means by it (a late hefsek, the day it
  was late for).
- `periodAt`, `cycleAt`: the period in effect at an instant, and the latest cycle begun by it.
- `sevenDaysOn`, `keepsSevenDaysOn`, `dayOfSevenOn`: the cycle whose seven days hold a date, until a sighting or the
  mikvah ends them, and a date's number in them.
- `daysBeforeHefsek`: a cycle's days before its earliest hefsek, both ends counted: the niddah ring's segments.
- `mikvahNightAhead`, `mikvahHeld`, `isMikvahNight`: mikvah night is still to come; an open shailah, of the cycle or
  older, keeps the mikvah from making her permitted, for the day card, the entry card and the reminder; a date is its
  evening.
- `SeparatedBy`, `SeparatedSpan`, `separatedSpans`, `separatedBy`: every stretch she is separated, by period (the
  wait for a hefsek apart from the niddah days before it), onah (until its required bedikah) or pending shailah, and
  what separates her at a moment. The calendar's tints, Today's ring and the Shabbos status all read it.
- `onahsWhilePermitted`, `onahsAwaitingBedikah`, `bedikahMissing`: the onahs that separate her while permitted, and
  those that wait for their bedikah within one permitted period (Today and the reminders).
- `checks`, `checksAsked`: the onahs that ask only for a bedikah in them and are not kept, and those with none in them
  yet.
- `DayCounts`, `dayCounts`: the day since the last period that set vestos, and the intervals before it.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/facts/EntriesNow.kt`

- `EntriesNow`: the entries as they stand at a moment, for the snapshot alone: those that count, and a mikvah entered
  ahead that waits for its nightfall, where she is that evening.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/facts/Snapshot.kt` _(selected)_

- `Snapshot`: the engine's one answer about the entries at a place and moment (`Engine.snapshot`). Every screen,
  notification and card reads it and only formats it; a missing fact is added here, never worked out beside it.
  - `today`, `Today`: Today's view, the day's name and Hebrew date, and the bedikos due now, one before the mikvah
    among them (`beforeMikvah`, `BedikahBeforeMikvah`, also once it is made).
  - `day`, `Day`: a day card's facts. `tints`: a day's calendar tints. `calendarDay`, `restTime`: what kind of day a date
    is, and when Shabbos or Yom Tov begins or ends on it. `occasions`: what reminders can be about.
  - `nextOnahBeinonis`: the next day whose day onah is onah beinonis, which the tour shows.
  - `weekdayBy`, `resting`: the last weekday up to a date, before any Shabbos or Yom Tov it falls in; and whether a
    moment is in one.
  - `sevenDaysSoFar`, `sevenDayInProgress`, `SevenDay`, `BedikahFact`, `BedikahAfterOnah`: the bedikos of the seven
    days, filed by the engine, those of the day a bedikah made now is one of, and those an onah calls for.
  - `dayInProgress`: the day whose card and ring are today's, not always the calendar's `date`.
  - `bedikahDay`, `bedikahOver`: the day Today's bedikos are of, the one that ended until the next day's bedikah may
    begin; and whether it is too late for one of a day, when one checked off is saved at its usual time that day.
    `SevenDay.isToday`: whether an entry made now is still of that day.
  - `entryDate`, `meantDate`, `usualTime`, `bedikahDayOf`, `bedikahCounts`, `bedikahDeadline`,
    `morningBedikahFrom`, `bedikahTimeOf`: an entry's day and usual time, a bedikah's day, whether it counts for it, when
    a day's bedikah is due and its morning one reminded of from, and a time that counts for a day's bedikah.
  - `timeInPlace`: when an entry with no time she gave, a hefsek, a mikvah or one still waiting for its time, is saved
    in another place: on its own day there, in its order among the other entries, a mikvah never before nightfall.
  - `mikvahNights`, `MikvahNights`: the nights a mikvah entered now can be of, which of them is tonight, the
    nightfall it counts from while that is ahead, and the date mikvah night is postponed to. Never the night
    of a fast (`fastsOn`).
  - `whenWasIt`: whether a new entry of a type, or a shailah about a bedikah, needs asking when it was, and the days,
    now or earlier, or the time of a bedikah's day, to ask for: what a screen shows in place of working out the stretch
    of Shabbos and Yom Tov itself.
  - `entryDays`: the day, and for a sighting or mikvah the onah, each entry of the last three periods counts for, to
    compare after an update.
  - `ravQuestions`: the questions for her rav that the notices raise up to now.
  - `openShailahs`: the shailahs still waiting for an answer, which a spot from before a hefsek is not.
  - `awaitedHefsekAt`: whether she waited for a hefsek at a moment, when a shailah can only be about spotting.
  - `preview` (`AnswerPreview`), `closing`, `pastPeriodTime`: Today as if a shailah were answered and whether it would
    count as a sighting, and the estimates for past periods.
- `Estimates`, `beforeDeadline`, `intoNight`, `noon`, and internal to the engine `hefsekBefore`, `mikvahBefore` and
  `MOMENT`: where an entry with no time of its own goes, half an hour ahead of a deadline or into the night, at noon
  until she chooses a time, or just before a limit; and a moment past an entry.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/facts/WhenWasIt.kt`

- `WhenWasIt`: what `Snapshot.whenWasIt` says to ask about a new entry: nothing, one of some days, now or earlier, or
  the time of a day.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/facts/Today.kt` _(selected)_

- `Action`, `type`: the button's actions, each with the entry type it records.
- `Ring`, `tone`: the status a ring shows. `Tone.SHAILAH_HELD` is a shailah asked while permitted, or open
  once she entered the mikvah, which keeps her separated until it is answered.
- `day`, `StatusLine.Dated`: the day a status line names, for opening it in the calendar, carried on the line.
- `Caution`, `of`, `aboutTonight`: the engine flag Today names, the most pressing first, and the first about mikvah
  night.
- `DayName`: what people call the day: the calendar's weekday, or Shabbos, Yom Tov and the night after them.
- `restEndedBefore`: the last stretch of Shabbos and Yom Tov to end, today or yesterday, on a `HalachicClock`: the day's
  name and what she is asked after it go by it.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/facts/Tints.kt` _(selected)_

- `Shade`, `DayTints`: a day's tints by kind of separation, and where a shailah waits on it, as shares of the day; and
  whether a bedikah of it was not clean.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/facts/Spans.kt`

- `joinTouching`: spans in order with those that meet or overlap joined, for any span type (the calendar's shades,
  the separated stretches of a Shabbos).

### `engine/src/commonMain/kotlin/app/fortyseah/engine/facts/Occasions.kt` _(selected)_

- `Occasion`: something a reminder can be about, with the moment it is about and when it is over.
- `RestState`: where things stand over a whole Shabbos or Yom Tov, for its one notification; `Rest` also names a mikvah
  night in it, and whether she prepares on that night itself.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/rules/Entry.kt` _(selected)_

- `isBedikah`: a bedikah, or a shailah about one answered OK; both check a bedikah off, in the engine and on screen.
- `asksAboutBedikah`: a shailah about a bedikah with a given answer; pending, it holds that bedikah's tick and
  counts as asked for the missing-bedikah warning.
- `isOfADay`: a hefsek or mikvah, of a day or a night, with no time row of its own.
- `hasTime`: whether an entry's saved time may be shown: not a hefsek's, a mikvah's or a missed bedikah's, which only
  stands for its day or night.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/Engine.kt` _(selected)_

- `computeTimeline`, `status`: pass one `clock` to several runs, so they share one zmanim cache. `status` from a
  timeline already worked out answers for another moment without a second run.
- `RULES_NUMBER`: the version of the app's answers, for telling whether two phones may differ and whether an update may
  count an entry for another day; engine/AGENTS.md says when it goes up.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/rules/RavQuestion.kt` _(selected)_

- `RavQuestion`: a question an earlier version left to her rav, whose answer still sets its rule,
  named on a rule as `Rule.question` or carried by a `STRICTER_DEFAULT` flag. Never add one: a rule has an answer.
- `RAV_NOTED`, `RAV_EACH_TIME`: his answer to a question that has no rule or had none then, and that he is to be asked
  each time.
- `askedEachTime`: the questions he is to be asked each time, the only ones the engine raises.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/rules/PlaceLeft.kt`

- `PlaceLeft`, `afterMove`, `withoutMistakes`: a place she left for one on another clock and when; the places left
  lately once she moved again, where a move on the same clock adds none; and those without a city picked by mistake.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/rules/Settings.kt` _(selected)_

- `PresetId`: the presets, each in its `MinhagGroup` with the general one first, and what a new phone starts on
  (`NEW_PHONE`) or settings with none stored mean (`UNSTORED`), which are not the same.
- `PresetId.under`: a group's presets, in their order.
- `Presets.of`, `Presets.custom`: a preset's settings, their rules read from `Presets.table`; never build one by hand.
- `BedikahPlan`, `START`, `of`, `on`, `keeping`, `keepsNone`, `leavesOutARequiredDay`, `BedikahTime`, `BedikahTime.of`:
  the bedikos of the seven days she is reminded of, none until she asks, read as
  `settings.bedikos`. `START` is what turning reminders on ticks. Only the Bedikos card reads the plan; Today, the week
  and reminders read the engine's `SevenDay.times` and `Occasion.BedikahDay.times`.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/rules/PresetTable.kt` _(selected)_

- `PresetTable`: every preset's rulings with their sources, parsed from docs/presets/presets.md.
  `cell` gives a preset's own cell or its root's, `ruledBy` whose ruling that is or that it is moot, and `values` a
  preset's value of every rule.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/rules/FixedRules.kt`

- `FixedRules`, `SHARED`: the calculator's numbers that no single option owns, read as
  `settings.fixed`; never write one in the calculator. A new one is a field with its source, valued once in
  `SHARED`. A number only some options use goes on their enum entries instead, required on each and null where it
  does not apply, as `HaflagahKept.shorter`, `LongCycles.cycles` or `BedikahBlood.leadOnahs`. `ONE_BEDIKAH` is the
  count of an onah's bedikah, and `OnahTimes.TWELVE_HOURS` the Aviasaf's onah. `reaches`: whether a mikvah's moment is
  at a nightfall or after it, the seconds of `nightfallAllowance` included.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/rules/SettingsCodec.kt` _(selected)_

- `SettingsCodec`: a new halachic rule is one field in the rules class (no defaults), set in `Presets`' start,
  plus one line here, built from its topic's section, in the order the Custom page lists it. Its options come from
  the enum's values. Then add `rule_<key>` and `option_<value>` strings in all three languages, with a `_short` one
  beside each too long for one line of the Custom list (docs/rules/40seah.md), and its row in docs/presets/presets.md,
  with a cell for every root preset, and its texts in `mekoros.xml`, in English and Hebrew, for each minhag with a cell
  (`MekorosTextTest`); a new topic also needs a `group_` string. A time is not a rule: it goes in the
  zmanim table.
- `unlike`: the rules that two settings have differently.
- `rows`: the rows that store settings; Custom keeps only the rules that differ from its base, never one her rav set.
- `isHerOwn`: whether a rule stands as she set it on Custom, not as its base or her rav's answer has it.
- `ruleFor`, `answersTo`, `fitting`, `withRavAnswers`: the rule a question sets, what her rav may answer to
  it, the answers that still fit, and settings with his answers applied.
- `withValues`: settings with each rule a lookup gives set to its value, as stored rows and the presets' table give
  them.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/calculator/MonthDates.kt` _(selected)_

- `MonthDates`: the same day of the Hebrew month in the months after a date, for the calculator's steps:
  `dateNextMonth` (null where the month lacks it), `aroundMissingDate`, `nextMonthDate`, `sameDayInMonthsAfter` and
  `monthDates`; and `nextRoshChodesh`, both its days.
- `stepped`, `stepBetween`, `stepsOutOfTheMonth`, `stepsToTheEnd`: a date that steps: the next one, the step from one to
  another, and whether it goes past the month or reaches its end.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/calculator/Flows.kt` _(selected)_

- `Flows`: where each flow lies (`duringLaterFlow`), and a haflagah's count in days or in onahs by the
  setting: `inOnahs`, `intervalAt`, `afterInterval`.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/calculator/OnahWindows.kt` _(selected)_

- `OnahWindows`: `of` gives an onah's times at a place, widened by the settings.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/calculator/OnahsAfterTravel.kt` _(selected)_

- `OnahsAfterTravel`, `KeptWindow`: `of` gives the times an onah is kept where she is, by the setting made longer by a
  place she left or saw in, which place it begins and ends by, and the onah it begins in.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/calculator/BeinonisCount.kt` _(selected)_

- `BeinonisCount`: the `days` of onah beinonis after a sighting, and whether one `isDay30` or its `isSecondDay`.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/calculator/VestRecord.kt` _(selected)_

- `flows`, `beginFlow`, `Flow.hefsekMade`: the flows the vestos go by (`Flow`), as a period can have more than one.
- `Pause.stopsDatesOn`: whether a pause stops a vest kavua of a date or a weekday on an onah.
- `nothingSeenAfter`: whether nothing was seen after a period through an onah, and she was not with child meanwhile.
- `missCountsOn`: whether an onah of a vest kavua that passes counts toward uprooting it, by the setting not in a
  pregnancy.
- `vestosEnd`: the onah of the next period, with which the vestos of the one before it end.
- `kavuaEnd`: where the onahs of a vest kavua after a period or a finding end, with what she sees next.
- `isWithChild`: whether she is in a pregnancy she entered.
- `previousOf`, `daysAt`: the flow before a period unless a pause comes between, and the interval in days from it.
- `daysTo`, `onsetOf`, `onsetBefore`, `cycleAt`: the days from a source to an onah, where its period or the one before
  began, and the days from there. `cycleForKavuaAt`: the cycles that count three in a row.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/calculator/SetKavua.kt` _(selected)_

- `onahsAfter`: every onah of an interval that is a vest kavua, from a period on while no other comes, by the setting one
  or three. `endOf`: the last onah of so many of its intervals.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/calculator/KavuaPatterns.kt` _(selected)_

- `weeksApart`: the whole weeks between two periods an interval of days apart, or null.

### `engine/src/commonMain/kotlin/app/fortyseah/engine/calculator/MikvahNightOnahs.kt` _(selected)_

- `mikvahNightSlot`: the onah of a cycle's mikvah night, as its hefsek planned it.

### `store/src/commonMain/kotlin/app/fortyseah/store/Store.kt` _(selected)_

- `Store`: the phone's database, 40seah's as `LocalStore`.
- `onLogged`: called for each change to a shared row made on this phone, once it is saved; not for the records of a
  file.
- `onSaved`: called once each time a transaction is saved, whatever it wrote. 40seah's `ModelCore` has it.
- `transaction`: saves several writes together, all or none (data/AGENTS.md says when).
- `kept`: a property that keeps in memory what it read from the store until something is saved. Inside a transaction it
  reads anew. Never keep a copy of stored rows any other way, but for one that Compose watches in a module with no
  `revision`, set in `onceCommitted` (store/AGENTS.md).
- `onceCommitted`: runs something once the transaction it is called in is saved, and never if that is undone.
- `write`, `log`, `cleanUpOnceCommitted`: how a repository changes a row, logs the change, and has the file cleaned of
  rows it removed.
- `cleanUpIfDue`: tries that clean-up again when it did not get done.
- `checkCanEdit`: what an app's own store says of when what is shared may change.

### `store/src/commonMain/kotlin/app/fortyseah/store/StoreParts.kt`

- `StoreParts`: marks the store's raw parts (its tables, clock and records). Only `:store`, `:data` and `:testkit` opt
  in.

### `store/src/commonMain/kotlin/app/fortyseah/store/ChangeLog.kt` _(selected)_

- `all`, `current`: every change record, for a backup or an export, and only those of the rows as they are now, for
  sharing.

### `store/src/commonMain/kotlin/app/fortyseah/store/Records.kt` _(selected)_

- `recordJson`: the one JSON form of stored rows, records and what sharing sends.

### `store/src/commonMain/kotlin/app/fortyseah/store/StoredSettings.kt` _(selected)_

- `Setting`, `PhoneSetting`, `SettingScope`: a setting's key and whether it may leave the phone. Never pass a key as
  text.
- `choice`, `switch`: a setting as a property, `var size by settings.choice(...)`: one of some choices, by its key, or a
  switch, each as it is at first until it is set.
- `isOn`: whether a switch is on, off until it is turned on, or on where it is so `atFirst`.
- `keys`, `putKeys`: a list of keys kept for a setting, such as his tiles.
- `hint`: a one-time hint's "shown" call, null once shown. In a screen, `rememberHint` reads it.
- `text`: the text a setting holds, or null when it holds none. `readAs` reads any other value, null when it cannot.
- `time`, `putTime`: a moment kept for a setting, to the millisecond.
- `putAll`: saves several settings in one transaction.
- `putOrRemove`: saves a value, or removes the row when it is null; `saveRows` does so for a whole table, such as the
  zmanim's.
- `putStart`, `isAtStart`: a shared setting's first value, older than any change so any other replaces it, and whether
  it still has it.
- `place`, `putPlace`: a place kept for a setting; `putPlace` can remove another in the same transaction.
- `places`, `putPlaces`: a list of places kept for a setting, such as the cities he saved. `StoredPlace` is a place in
  a row that holds more.
- `shitos`, `saveShitos`, `resetShitos`: the luach list, kept on the phone, over the starting list its app gives.
- `all`: every setting kept, for a problem report: this phone's own, and the shared ones too unless it is told not to.

### `data/src/commonMain/kotlin/app/fortyseah/data/LocalStore.kt` _(selected)_

- `canEdit`, `viewing`: whether this phone may change its calendar, decided only here, and whether it shows another
  phone's. The store refuses every change to the calendar while it may not.
- `shareState`: what sharing keeps between runs. Written in a transaction that fails, it is as it was.

### `data/src/commonMain/kotlin/app/fortyseah/data/EntryRepository.kt` _(selected)_

- `active`, `forEngine`: the entries, read once until the next write.
- `edit`: every change to an entry but its deletion, a rav's answer too, in one call and so one change record.

### `data/src/commonMain/kotlin/app/fortyseah/data/Replay.kt` _(selected)_

- `replay`: takes in the records of a backup or another phone, newer rows winning.
- `TIMES`: the only times that a record from elsewhere may give.

### `data/src/commonMain/kotlin/app/fortyseah/data/StoredEntry.kt` _(selected)_

- `date`: the civil date of an entry, where it was made.
- `BedikahSlot`, `bedikahSlot`: which bedikah of the day an entry checks off, kept in its payload.
- `slot`, `ofDay`: the slot a bedikah of the seven days is checked off in, and when in the day a slot's bedikah is, one
  numbering; null for one of no day, after an onah or before the mikvah.

### `data/src/commonMain/kotlin/app/fortyseah/data/SettingsRepository.kt` _(selected)_

- `OFFERED_SHITOS`, `STARTING_SHITOS`: the luach times 40seah's Zmanim page can have, and those on until she chooses.
- `CalendarSetting`: a setting of the calendar, which is shared.
- `halachic`, `storedRules`: the stored halachic rule values, with the calendar's times, `halachic` read once until the
  next write; `minhagRules` leaves out her own answers, for a calendar that is not hers.
- `startOnNewPhonesPreset`: a new phone's preset, stored so that a pick made anywhere replaces it.
- `withHers`: a minhag's rules with her own bedikos and her rav's answers.
- `saveHalachic`: the rules and the calendar's times, in one transaction; a named preset always counts by its own
  times.
- `ravAnswers`, `answerRav`: her rav's answers, one shared row each.
- `bedikahPlan`, `saveBedikahPlan`: the bedikos of the seven days she is reminded of, one shared row, none until she
  turns them on.

Code for both the desktop JVM and Android (javax, java.\*) goes in a module's `javaMain` source set, which every
multiplatform module has (root `build.gradle.kts`).

### `store/src/jvmMain/kotlin/app/fortyseah/store/Driver.jvm.kt` _(selected)_

- `openDriver`: the database, on each platform (also `Driver.android.kt` and `Driver.ios.kt`). In memory with no name on
  Android, by `openMemoryDriver` on iOS, and as `:memory:` on a computer.

### `store/src/iosMain/kotlin/app/fortyseah/store/Driver.ios.kt` _(selected)_

- `folderOutOfBackup`: the database's folder on the iPhone, which it takes out of the phone's backup; debug mode's
  log is kept there too.

### `data/src/iosMain/kotlin/app/fortyseah/data/NSDataBytes.kt`

- `toNSData`, `toByteArray`: copies between Kotlin's `ByteArray` and Apple's `NSData`.

### `data/src/iosMain/kotlin/app/fortyseah/data/CoreFoundation.kt`

- `owned`, `cfDictionary`, `cfData`, `toByteArray`: what Apple's C frameworks take and give, released when the
  `memScoped` around them ends.

### `data/src/javaMain/kotlin/app/fortyseah/data/Streams.java.kt`

- `readAtMost`: reads a stream with a size limit.

### `data/src/commonMain/kotlin/app/fortyseah/data/PhoneCrypto.kt`

- `PhoneCrypto`, `phoneCrypto`: the phone's own AES-GCM, PBKDF2, SHA-256, HMAC, P-256 and random bytes, the app's only
  crypto. Null on an iPhone until `useAesGcm`, and in a Kotlin test on the simulator.
- `KeyPair`, `isPublicKeyForm`: a P-256 key pair as bytes, and whether bytes have a public key's form.
- `sealWithNonce`, `openWithNonce`: AES-GCM with a new random nonce in front, so no caller picks one.
- `bigEndian`: a number as the four bytes that are sealed or hashed.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/ShareCode.kt`

- `ShareCode`, `serverAddress`: the QR code's text, and the one check of a server's address.
- `base64Url`: base64url without padding, as the code and the boxes' names are written.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/ShareKeys.kt`

- `shareRoot`, `shareKeys`, `pairingBox`, `ShareKeys`, `Box`: every key and box name of sharing, from the two public
  keys. Never derive one elsewhere.
- `wiping`, `Secrets`: runs a step and overwrites every key it kept, also when it fails or is cancelled.
- `hkdfExtract`, `hkdfExpand`: HKDF over the phone's HMAC, which these are built on.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/SealedFile.kt`

- `SealedFile`, `MAX_BYTES`, `seal`, `open`, `Opened`, `Note`: the file the relay holds, a text or a note that sharing is
  over. `open` never throws.
- `CalendarFile`, `Receipt`: what is written in it.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/SharedCalendar.kt`

- `checksum`: tells whether two phones hold the same calendar.
- `replaceCalendar`, `removeCalendar`: puts another phone's or a file's calendar in place of the whole one here, or
  removes it, in one transaction with what else has to be saved, and leaves nothing of the old one in the file.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/ShareState.kt`

- `ShareState`, `Pairing`, `Sending`, `Showing`, `Link`, `WaitingNote`, `LastTry`, `Failure`: what sharing keeps
  between runs, read and written as `LocalStore.shareState`. `Failure` is also what the status page says of a failed try.
- `CountedDays`, `withTry`: days counted by tries, at most one a day whatever the clock does: for the days without a
  file, a waiting note and a key store that fails.
- `tried`: a pairing with what its last try found, the same on both phones.
- `changing`: a state with its pairing changed, if it is of the kind named. `SharingWork.change` saves one.
- `withReceipt`: her sharing with a receipt just read, and what a new one says of his phone.
- `NOT_TAKEN`: the mark of a file on its way, which the relay may not have.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/Sharing.kt`

- `Sharing`: the one way to share, show, sync and stop, on either phone, with `status`, `plan` and `reportLines` for the
  screens, the background and a problem report. `goesOn` is whether neither phone stopped. Call it on the main thread.
- `SharingPhone`, `sharingPhone`: what it takes from the phone (crypto, key store, relay, background), null on the desktop.
- `ShownCode`, `ShareResult`, `ShowResult`: the code on his screen, and what came of pairing on each phone.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/SharingWork.kt`

- `SharingWork`: what the steps of pairing (`PairPhones.kt`), her sync (`HerSync.kt`) and his (`HisSync.kt`) are made of:
  the saved state, requests to the relay, the keys, the waiting notes, and what became of a try. Only `Sharing` runs them.
- `failureOf`, `ended`, `attempt`: runs what may fail and gives back the failure; puts how a try ended on the status; and
  both, for a try of its own. A step of a sync lets its failure through to `Sharing.tryInTurn`, which records it, and says
  itself that it went well, but for a phone without its key.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/SharingStatus.kt`

- `SharingStatus`, `SharingLine`, `status`: the Sharing page's one line, its red dot and the last try's time, decided only here.
- `SyncPlan`, `plan`: what the phone should wake the app for.
- `goesOn`: whether the two phones share, and neither stopped.
- `fileDue`, `matched`, `otherChecksum`: whether her calendar has to be sent, and what his receipt says of the last file.
- `DAY`, `asTime`: a day in milliseconds, and a stored time as an `Instant`.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/Relay.kt`

- `Relay`, `Fetched`, `RelayUnreachable`, `STANDARD_RELAY`: the server that holds the sealed files, and its one failure.
- `httpRelay`: the relay at an address, over the phone's own HTTP (`HttpRelay.java.kt`, `HttpRelay.ios.kt`).
- `HttpRelay`, `HttpExchange`, `HttpAnswer`: what is asked and how an answer is read, once for both phones, which only
  carry one request each.
- `FIXED_HEADERS`, `MARK`, `PATIENCE`: the headers every request has, the one only the relay answers with, and how long a
  phone waits.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/Deflate.kt`

- `deflate`, `inflate`: the phone's own zlib, with a limit on what bytes may open to.

### `data/src/commonMain/kotlin/app/fortyseah/data/sync/KeyLock.kt`

- `KeyLock`, `KeyLockBusy`: seals sharing's root key with a key of the phone's key store (`AndroidKeyLock`,
  `AppleKeyLock`).

### `androidApp/src/main/kotlin/app/fortyseah/android/FortySeahApplication.kt` _(selected)_

- `planAhead`: what Android does while the app is closed, set again: the reminders, and the jobs of `SyncJob` when the
  phone shares. Call it after any change that no screen saw.

### `ui/src/iosMain/kotlin/app/fortyseah/ui/MainViewController.kt` _(selected)_

- `planAhead`: the same on the iPhone: the reminders, and the next sync of `IosSync` when the phone shares.

### `ui/src/iosMain/kotlin/app/fortyseah/ui/IosSync.kt` _(selected)_

- `finishedInBackground`: has iOS let the app run until a job is done, should it leave the screen meanwhile.

### `ui/src/iosMain/kotlin/app/fortyseah/ui/IosPlatform.kt` _(selected)_

- `infoString`: a text of the iPhone app's `Info.plist`, such as its version or name.

## An app's frame

`shell` holds what every app on this base needs apart from its features.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/PageMotion.kt`

- `PageStack`: an app's back stack, or its first run's steps, drawn with Navigation 3. A page slides, with the finger on
  a held Back, or comes at once when the phone asks for less motion or the page is a tab's. Never use `NavDisplay`
  yourself.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/AppTheme.kt`

- `AppTheme`: what an app draws its screens in: its palette, and the phone's motion and clock settings.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/BackStack.kt`

- `BackStack`, `pages`, `push`, `close`, `closeOnTop`, `backToRoot`, `startOver`: what is open in an app, its root always. An app's
  model keeps one and says what its pages are; 40seah's is in `PagesModel`. `last` is the top page of one kind, such as
  the tab under a card.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/AppState.kt`

- `AppState`: what every app's model is built on: `now`, `revision`, which `changed` raises, `inFront`, `returnedAt`,
  and `returnToApp` and `leaveApp`, which the phone calls.
- `rememberFromPhone`: something asked of the phone, such as a permission, read again on the way back from its settings.
  In 40seah, use `AppModel`'s own, which reads again once the phone finds her too.
- `rememberHint`: a one-time hint's "shown" call in a screen, null once shown, read again when settings change.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/Now.kt`

- `rememberNow`: the moment the screens are drawn for, read again each minute while the app is in front and whenever
  something changed.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/PhoneApp.kt`

- `PhoneApp`, `appVersion`: what the phone says of the app that runs on it; an app's `Platform` is one.
- `memoryDriver`: a database in memory, for the tour; a phone without one has no tour.
- `release`: the app's version without the `+` build CI adds to a test build, as the changelogs name it.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/PhoneNotification.kt`

- `PhoneNotification`: what an app hands either phone to show: its words, when, not before and until when, how exact, and
  its button.
- `NotificationText`, `title`, `body`: a notification's locked and unlocked faces, and its unlocked text split
  into a title and a body for phones that show them apart.
- `NotificationTime`: a moment (`At`), or a time on the phone's own clock wherever it is (`OnPhoneClock`).
- `NotificationTiming`, `window`: how near its time one has to come, and between when a phone may show it.
- `DAYS_SET_AHEAD`: how many days ahead Android is given an app's notifications.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/PhoneReminders.kt`

- `PhoneReminders`: whether the phone lets an app's reminders come and keep coming, and its pages where they are
  allowed; `AndroidReminders` and `IosNotifications` fill it in.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/ReminderPermissions.kt`

- `ReminderPermissions`: what the phone has to allow for reminders to come and keep coming, a row for each, with room
  for rows only one app needs.
- `PermissionRow`: one such row: a tap opens the phone's page, and once allowed it has a check.
- `rememberNotificationsAllowed`: whether the phone lets reminders come.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/WhatsNew.kt`

- `WhatsNew`, `notes`: an update from the version last shown to the one running, and the sections of a changelog it
  shows.
- `updateSince`: the `WhatsNew` to show after an update, or null when nothing is new since the version last shown.
- `ReleaseNotes`, `releases`: a changelog's sections, newest first, each a version and its one-line items;
  `beta`: a release whose micro number, the third, is not 0, which What's new marks as a beta.
- `changelog`: a language's changelog file, as the repository and the app's files name it.
- `Changelogs`: how an app reads its changelogs and links to them; 40seah's is `changelogs`, beside `AppModel`.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/WhatsNewSheet.kt`

- `WhatsNewSheet`: the What's new card, over Today after an update and from Settings, About.
- `WhatsNewList`: the card's content, which an app's tests draw with its own changelogs.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/Search.kt`

- `find`: what typed words find in a list, by each thing's name and its other words, best first. It compares as the city
  search does (`SearchKey`).

### `shell/src/commonMain/kotlin/app/fortyseah/shell/Settings.kt`

- `SettingsPage`: the Settings tab: its title, the search box, and what was found or else the app's own sections.
- `SettingTarget`: the card a tap on a setting opens, with its title, and its row's icon or the card it is under.
  40seah's is `Card`.
- `SearchableSetting`, `settingsFound`: a setting the search can find by its title or other words, and what a query
  finds among an app's.
- `LanguageChoices`, `languageName`: the language card, which the first run's Language step shows too, and a
  language's name in itself, the language row's value.
- `LanguageQuestion`: the first run's Language step.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/Tour.kt`

- `TourPages`, `TourText`: an app's tour: its pages, each with its title and sentence over its picture, with Back, Skip and
  Continue. An app has its own pages and what they play on; 40seah's are in `ui`, the zmanim app's in `luach-ui`.
- `PlayedPicture`: a page's picture, which plays the app's own screen in a `Showcase`, with Pause, Play or Play again.
- `PlayedAgain`: what a picture plays on, opened anew each time and closed after.
- `TourOffer`: the last page of a first run, which offers the tour and says where it is found later.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/MadeUp.kt`

- `MadeUp`, `CITY`, `at`, `clock`: where and when what an app makes up to show itself is, as in its tour.
  Tests use `TestPlaces` and `TestClock`.

### `shell/src/commonMain/kotlin/app/fortyseah/shell/About.kt`

- `AboutChoices`: Settings' About card: the version, What's new, the source, the privacy policy, the license and the
  app's own way to report a problem, with room for its own links and more. 40seah's `AboutCard` adds its
  website and puts the pool under it.

### `shell/src/androidMain/kotlin/app/fortyseah/shell/AndroidApp.kt`

- `AndroidApp`: `PhoneApp` on Android, which an app's own phone delegates to.

### `shell/src/androidMain/kotlin/app/fortyseah/shell/PhoneAlarms.kt`

- `PhoneAlarms`, `replace`, `show`, `exactAllowed`: an app's alarms, set in place of the last ones, and the notifications
  they show; and whether the phone lets the app set an exact one, which the zmanim app's widgets ask too.
- `AlarmStyle`: an app's own names for its alarms, its notifications' color and their icon, which it reads as each one
  shows, whether a locked phone hides their words, and whether one leaves by itself once it is over. 40seah's is
  `REMINDERS`, beside `ReminderReceiver`, and the zmanim app's `ALERTS`, beside `AlertReceiver`.

### `shell/src/androidMain/kotlin/app/fortyseah/shell/AlarmReceiver.kt`

- `AlarmReceiver`: what the phone wakes for an alarm, a notification's button and a restart. An app's own is an empty
  class, as its manifest and its alarms go by the class's name.
- `AlarmApp`: what an app's `Application` gives it: whether any may show now, which only 40seah asks, the channel's name,
  the button, and `planAhead`.
- `BroadcastReceiver.finishLater`: does what a broadcast asks for off the main thread, and has the phone keep the app
  awake until it is done.

### `shell/src/androidMain/kotlin/app/fortyseah/shell/AndroidReminders.kt`

- `AndroidReminders`: `PhoneReminders` on Android, for an `AlarmApp`.

### `shell/src/androidMain/kotlin/app/fortyseah/shell/PhonePauses.kt`

- `pausesWhenUnused`, `isSamsung`, `neverSleepingList`: whether Android may pause the app when it goes unused, and
  Samsung's own list of apps that never sleep.

### `shell/src/iosMain/kotlin/app/fortyseah/shell/IosNotifications.kt`

- `IosNotifications`, `start`, `replace`, `refreshAllowed`: the same on the iPhone, with `PhoneReminders`: whether iOS lets
  the app notify, its prompt for it, the notifications set ahead, and their button. 40seah's is in `IosReminders`.
- `request`: what iOS is given for a `PhoneNotification`, null for one less than a second away.

### `shell/src/androidMain/kotlin/app/fortyseah/shell/AppActivity.kt`

- `AppActivity`: an app's one activity: draws its screens edge to edge, gives its model the phone while it is open, and
  tells the model when the app comes to the front and leaves.
- `toFront`: the intent that brings an app to the front as its icon does, for a notification or a link.

## Bug reports

The `diagnostics` module: the page that reports a problem by email, debug mode, its log and the full report a
tester saves and sends, shared by every app on this base. It holds no niddah rule or text
(`SharedModulesTest`). An app adds its own sections to the report.

### `diagnostics/src/commonMain/kotlin/app/fortyseah/diagnostics/DebugLog.kt`

- `DebugLog`, `KEEP`, `on`, `available`, `start`, `turn`, `note`, `lines`: debug mode (`on`, read as state) and its
  log on the phone, the last lines kept and deleted when it is turned off, with crashes noted. Each app calls
  `start` once at launch (a test ends it with no folder) and `note` for what is worth knowing, never what the report's
  records already hold.

### `diagnostics/src/commonMain/kotlin/app/fortyseah/diagnostics/Report.kt`

- `ReportedApp`, `facts`, `mail`: the app a report is about, its facts (version, phone, language) as every report and
  the AI prompt state them, and the link that opens an email with the person's words and those facts.
- `PERCENT`: a link's percent encoding, for the stdlib's `toHexString` and, in a test, `hexToByteArray`.
- `Report`, `text`, `fileName`: a full report as one text file, and the name it is saved under.
- `ReportSection`: a part of a report from the app.

### `diagnostics/src/commonMain/kotlin/app/fortyseah/diagnostics/ReportScreens.kt`

- `AdvancedSection`: Settings' last section, the Debug mode switch.
- `ReportPage`: Report a problem: the person's own words, emailed; the app's prompt to copy into an AI app; the public
  issues; and in debug mode the full report, saved as a file.
- `FullReport`: that report and how it is saved, from an app that has debug mode.
- `ReportTexts`: what an app says of itself on that page: the ends of its two notes, and its prompt.
- `reportPrompt`: the prompt an app's report page copies into an AI app, from what the app is and what only it adds.

### `ui/src/commonMain/kotlin/app/fortyseah/ui/model/ProblemReport.kt`

- `problemSections`: 40seah's sections of a report: settings, records and what is worked out, as the phone has them,
  and how sharing stands where it is on. Of another phone's calendar it holds nothing.

## Test fixtures

Fixtures are synthetic and say so. Never commit a real history.

### `testing/src/commonMain/kotlin/app/fortyseah/testing/Fixtures.kt`

The `:testing` module holds the fixtures every module's tests share, of either app. Every multiplatform module's
`commonTest` depends on it (root `build.gradle.kts`), and nothing that ships does. 40seah's own fixtures are in
`:testkit`.

- `TestPlaces`: places used across the tests.
- `brooklyn`, `jerusalem`, `melbourne`, `helsinki`, `tromso`, `london`, `boston`, `miami`: each a city of `TestPlaces`.
- `losAngeles`: another, far to the west.
- `tzfat`: on a mountain in Eretz Yisroel.
- `tiberias`: in Eretz Yisroel, below the level of the sea.
- `fairbanks`: far north, its June sunset after 12 AM.
- `naryanMar`: farther north, its last sunrise before the midnight sun is before 12 AM.
- `longyearbyen`: farther north, more than 8.5° dark all day in December.
- `oslo`: its June nightfall is after 12 AM.
- `vancouver`, `buenosAires`, `johannesburg`, `oppositeYerushalayim`: for which way Yerushalayim is, such as almost
  straight north, or not known by the shortest way.
- `kemi`: its sun stays up for a single day in some years.
- `nearThePole`: where no one lives, more than 16.1° dark all day in December.
- `pagoPago`: farthest west of Yerushalayim, where the month's first night can be its first time of Kiddush Levana.
- `at`: the moment a place's clocks show a local date and time written as text.
- `TestClock`: a clock the test moves by hand. `beforeRead` can stop the app at a look at the time.
- `emptyStore`, `settingsIn`: the shared store on an in-memory database of its own, and the settings kept in one, for the
  tests of shared modules and the zmanim app. 40seah's is `freshStore`.
- `freshDriver`: a new in-memory database with the current schema.
- `emptyDriver`: one with no tables, on each platform (`TestDriver.jvm.kt`, `TestDriver.ios.kt`), for the migration tests.
- `TestSetting`, `homePlace`: a made-up setting, the phone's own unless told otherwise, and the one a place is kept in.
- `everyShita`: every luach time with all its shitos on.
- `offeredShitos`: a made-up choice of luach times with their shitos, as an app has that does not offer them all.
- `startingShitos`: every luach time with those of them on at first.
- `LEADING_MATTERS`: moments in Brooklyn and what leads the zmanim app's banner at each, everything that ever does.
- `EARLY_TZEIS`: a moment on Shabbos after the Baal HaTanya's tzeis, before Shabbos is out.

### `testing/src/commonMain/kotlin/app/fortyseah/testing/Clocks.kt`

- `startingClock`, `chabadClock`, `degreesClock`: a `HalachicClock` by the starting rules, with the Baal HaTanya's times,
  and with nightfall at 8.5°.
- `restEnd`: when a Shabbos or Yom Tov ends.

### `testkit/src/commonMain/kotlin/app/fortyseah/testing/Stores.kt`

- `freshStore`: 40seah's store on an in-memory database of its own, with the current schema.
- `restoreFrom`: restores in a store the backup file another store writes.
- `noteOnAnswer`: gives a stored shailah a note on its answer, as older versions saved one.

### `testkit/src/commonMain/kotlin/app/fortyseah/testing/SharingFixtures.kt`

- `TestKeyLock`: a phone's key store in memory, whose key a test can lose (`lost`) or keep from answering (`busy`);
  `opens` is how many roots its key still opens.
- `Couple`: two phones and the relay between them, `pair`ed as they would in person, with his app's own `Sharing` if
  given; `sheAdds` changes her calendar, `sheAddsTooMuch` past what the relay takes; `heHasHisOwn` gives his phone an
  entry and `hisEntries` lists what is on it; `anotherPhone` is a new one on the same relay;
  `shareUnsent` and `shareUnheard` share by a phone's code as her answer, or the word that it came, is lost, and give
  the code; `shareTooLate` is `shareUnsent` with the connection back only once the code is over.
- `SharingTestPhone`: one such phone, which a test can close and `open` again, fill up (`room`) or give a `background`;
  `onArrival` runs as her calendar first comes. `phone` is what an app opened on it is given (`AppModel`'s `phone`).
- `WatchedDriver`: a database driver that a test hears each write from, and can stop one of.
- `PhoneFull`: what every write throws on a phone that is full. `discard` closes a phone that a long loop made.
- `MemoryRelay`: a relay in memory that a test can make fail, forget a box, lose a request or its answer, or hold one
  (`before`, `after`, `holdRequests`), or do late what a phone gave up (`landLate`, `loseGivenUp`); its `calls`.
- `AppStopped`: thrown where `MemoryRelay.stopBefore` closes the app.
- `addEveryKind`, `DELETED_ENTRY`: fills a store with every kind of change, and with what is never shared.
- `withUnknownType`, `withUnknownField`, `inANewerFormat`: a record or a sealed file as a later version might write it.
- `fileThatSets`: a records file that sets one of the phone's own settings, as a false calendar or a false file might.
- `workings`: all that the engine works out from a store, as text, to compare two phones.
- `fiveYears`: a store with five synthetic years of entries, for what depends on a full calendar's size.

### `testkit/src/commonMain/kotlin/app/fortyseah/testing/History.kt`

- `History`: builds entries one line each, in local time at a place, or at an instant recorded at another place;
  `sightingAfterSunset` places one by sunset; `bloodOnBedikah` adds a shailah about a bedikah answered niddah,
  `spotting` one about a spot; `timeline` works it out where she is now, having `left` other places for it;
  `todayView` is what Today shows at a local time; `snapshot` is the engine's snapshot at an instant, where she is then.
- `add`: saves a `History` in a store.
- `sampleSighting`, `sampleSeparation`, `sampleCycle`: the one sample history the screen tests share, in Brooklyn;
  the first two take another place.
- `byDay`: a history of periods by day, on the dates given.
- `mikvahDue`: a history whose mikvah is due on a night, in Brooklyn or at another place, for what is asked on certain
  days.
- `sevenDaysCheckedOn`: seven days from 9 January 2027 with a bedikah on the days given, for what a missed one does.
- `findings`, `tenthsFromShevat`: blood on a bedikah on each date given, and the 10ths a vest of a date takes them on.
- `lateSunsetSeparation`: a hefsek and seven days in Fairbanks in June, where the sun sets after 12 AM.
- `postponedSeparation`: a history whose mikvah night Yom Kippur puts off by a day.
- `LocalDate.at`: a time of a day as an instant, in Brooklyn or at another place.
- `mikvahNightStart`: when the one mikvah night of the next two weeks begins, by a store's entries.
- `rests`: the Shabbosos and Yamim Tovim in a snapshot's next days.
- `sunset`: sunset to the second, in Brooklyn or at another place.
- `nightfall`: when a night begins, by the Chassidish preset, in Brooklyn or at another place.
- `mikvahAhead`: a mikvah entered before its night, as the app saves it, at its nightfall.
- `EVERY_BEDIKAH`, `REMINDED`, `days147`: the bedikos of every day of the seven, the Chassidish preset with them, and
  those of days 1, 4 and 7 at one time, a plan a rav may give. A preset by itself has none.
- `chassidishClock`: a `HalachicClock` with the Chassidish preset's times.
- `hebrewDay`, `thirtiethBeforeAShortMonth`: find dates.
- `customVestos`, `customSeparation`: a named preset, Chassidish unless given, with one topic changed.
- `askedEachTime`: settings, or a preset, whose rav is to be asked a question each time, so its rule's stricter side stands.
- `uprootedByPasses`: settings whose vest kavua is uprooted by its onahs passing alone, with no bedikah asked for.
- `slots`, `onah`, `code`, `kinds`, `KavuaKind.key`: readable timelines, reasons and vest kavuas, as the golden fixtures
  write them.
- `rulesUnlike`: the values of the rules in which one preset's or Custom's settings differ from another's.
- `flagKinds`, `mikvahNightDate`: a timeline's flags, and the civil date of its last mikvah night.
- `slotsKeptFor`: the onahs kept for a reason of one code.
- `vestSlots`: the onahs kept for a vest of their own, without those kept only as an Or Zarua onah.

### `testing/src/jvmMain/kotlin/app/fortyseah/testing/CpuTime.kt`

In `:testing` so the engine's and the zmanim module's speed tests share it.

- `fastestCpuTime`: the speed tests' only timer.
- `scaledBudget`: a budget scaled to this machine.
- `measureCpuTime`, `machineScale`, `referenceWorkload`: what these two are built on.

### `places/src/commonTest/kotlin/app/fortyseah/places/SamplePlaces.kt`

- `SamplePlaces`, `cities`, `zips`, `countries`, `admin1`, `bytes`, `index`: a small city list in the real file
  format, for the place tests.
- `runNow`: runs a suspend function that never really suspends.

### `data/src/commonTest/kotlin/app/fortyseah/data/KeyDerivationTest.kt`

- `KeyDerivationTest`: the PBKDF2 keys every phone's crypto must derive, so an export opens on any phone. Each
  platform's test passes its key derivation to it.

### `data/src/commonTest/kotlin/app/fortyseah/data/sync/KeyAgreementTest.kt`

- `KeyAgreementTest`: the published answers every phone's key agreement and hashes must give. Each platform's test
  passes its `PhoneCrypto` to it.

### `data/src/commonTest/kotlin/app/fortyseah/data/sync/RequestHeaders.kt`

- `assertHeadersSayNothing`: the one check of what a request to the relay may say in its headers, on each platform.

### `data/src/jvmTest/kotlin/app/fortyseah/data/sync/CoupleFiles.kt`

- `paired`: a test on a `Couple` that has paired.
- `lineAndDot`: what a phone says, and whether with a dot.
- `box`: where her answer to a code goes.
- `someoneAnswers`: someone else answers a code before her.
- `ALL_IS_WELL`: the two lines his page can have while all is well, her calendar just come or here already.
- `bothSync`, `assertBothMatch`: a change reaches his phone and his receipt hers; the lines, dots and calendars match.
- `sending`, `showing`, `keys`, `opened`: each phone's state, the keys of both, and what the relay holds in a box.
- `sendByHand`, `answerByHand`, `putByHand`: a calendar, a receipt or any text sealed as the other phone would.
- `assertNote`, `assertNotesAreOut`: a note is on the relay, and a phone that saw it there keeps nothing of it.

### `engine/src/jvmTest/kotlin/app/fortyseah/engine/rules/GoldenFixtureTest.kt` _(selected)_

- `goldenFixtures`: the golden fixtures' files, by name.

### `testing/src/commonMain/kotlin/app/fortyseah/testing/Thorough.kt`

- `thorough`: whether the long loops run in full (on the JVM) or trimmed (on the iPhone simulator).

### `testing/src/phoneTest/kotlin/app/fortyseah/testing/PhoneTest.kt`

For a test that needs an Android phone, run by `docker/dev.sh devicetest`. The root `build.gradle.kts` adds this folder to
every such test.

- `PhoneTest`: a test on a phone that lets the app notify. It reads the alarms the phone holds for the app and what the
  phone shows, asks its `shell`, has an alarm or a button go off, one from before an update too (`goOffFromBefore`),
  and waits until the app is done with it, checks that one shows only until it is over, and runs a step on the main
  thread.
- `HeldAlarm`: when an alarm goes, for how long after it may, and whether it wakes the phone.

### `zmanimApp/src/androidTest/kotlin/app/fortyseah/zmanim/android/ZmanimPhoneTest.kt` _(selected)_

- `ZmanimPhoneTest`: a `PhoneTest` of the zmanim app.
  - `change`: changes what he set and waits until the app has planned ahead again.
  - `model`: the screens' model of an app just installed, at a time in Brooklyn.
  - `inEveryLanguage`: runs a test with the app in English, Hebrew and Yiddish, as `:screenkit`'s does.

### `zmanimApp/src/androidTest/kotlin/app/fortyseah/zmanim/android/WidgetPhoneTest.kt` _(selected)_

- `WidgetPhoneTest`: a home screen widget as a home screen draws it, in Android's own sizes for so many cells, with what
  holds for every widget: nothing is cut, it runs from the right, a tap opens Today.
  - `told`, `shown`: what the widget draws from at a time, and its views in a size.
  - `atEveryTextSize`, `inLook`: with the phone's smallest, usual and largest text, and dark or light.
  - `put`, `held`: puts it on a home screen, and what the phone then holds for it.
  - `cuts`: what cannot be read whole in it.

### `zmanim/src/commonTest/kotlin/app/fortyseah/zmanim/Todays.kt`

- `startingChoices`, `leads`, `card`: what the zmanim app's Today starts with, the matter that leads its banner, and the
  card of one kind.

### `ui/src/commonTest/kotlin/app/fortyseah/ui/VersionedPhone.kt`

- `VersionedPhone`: a phone running an app version, which a test can change as an update would.

### `calendar-ui/src/commonTest/kotlin/app/fortyseah/calendar/ui/model/PlainGrid.kt`

- `plainGrid`: a month in Brooklyn of an app that adds nothing to a day.

### `zmanim-ui/src/jvmTest/kotlin/app/fortyseah/zmanim/ui/TestPage.kt`

- `Page`, `friday`, `fridayNoon`: the Zmanim page of any day in Brooklyn, looked at on a Friday at noon.

### `zmanim-ui/src/jvmTest/kotlin/app/fortyseah/zmanim/ui/place/TestLocations.kt`

- `TestLocations`, `TestLocator`, `TestRules`, `keeper`: a `LocationKeeper` with its phone and an app's rules, all of which
  a test sets. In 40seah's own tests the phone is `LocationPhone`, a whole `Platform`, which `zmanim-ui` cannot see.

### `ui/src/commonTest/kotlin/app/fortyseah/ui/LocationPhone.kt`

- `LocationPhone`: a phone that can be asked for location, allowed or not, with a clock a test can set.

### `ui/src/commonTest/kotlin/app/fortyseah/ui/ReminderPhone.kt`

- `ReminderPhone`: a phone that may let reminders come, stop an app left unopened, keep a list as Samsung does, and let
  an app choose its language and its icon.
- `everyReminderOn`, `everyReminderOff`: her notification settings with every kind turned on, or off.

### `screenkit/src/jvmMain/kotlin/app/fortyseah/screenkit/Contrast.kt`

- `luminance`, `assertContrast`: a color's WCAG relative luminance, and a check that two colors reach a contrast
  ratio, for colors in the palette and pixels read from a drawn screen alike.
- `assertReads`: every color the shared pieces draw reads well in an app's palette. Each app's palettes are checked so.

### `screenkit/src/jvmMain/kotlin/app/fortyseah/screenkit/AppScene.kt`

- `drawingApp`, `AppScene`: an app kept on screen, a phone's unless given a window, while a test works it: draws frames,
  reads its pixels and where a text stands, presses Back and lets it settle (`goBack`), holds it part way or lets it go,
  taps a text once, or twice as a double tap, or an icon by its name, holds a piece and drags it onto another, or moves
  it about with a check at each step (`holding`), puts two fingers down, does what a screen reader calls by name, turns
  to a pager's next page, types in a field, says if a button is off, a switch on, a choice the one chosen or the phone's
  screen kept on, reads the texts and the icons' names on screen, scrolls the page on top and reads its scroll, and
  saves its state to draw it again as after a recreation.

### `design/src/jvmTest/kotlin/app/fortyseah/design/DuskGlossary.kt`

- `duskGlossary`: a synthetic glossary of one term, dusk, whose page marks itself and a term it does not know, for
  the design module's tests of underlined terms.

### `screenkit/src/jvmMain/kotlin/app/fortyseah/screenkit/ScreenKit.kt`

The drawing support every module's screen tests share, 40seah's and the zmanim app's. A module's
`jvmTest` depends on `:screenkit`.

- `ScreenshotTests`, `themed`, `lightAndDark`, `inLanguage`: drawing off screen in a `TestWindow`, in the theme,
  light and dark (either after a `tap` or some `frames`), in a language, in 40seah's `palette` or the one passed. Each test starts in English. Images go to
  the module's `build/screenshots`, and a test that checks pixels passes `read`; none gets an image it must close.
- `pixels`: what a scene draws on, which `whileComposed` and the drawings close with it, as Compose does not.
- `usePixels`: what a test reads from the pixels of a frame of a scene kept on screen; closes it after.
- `at`: the color of one pixel of a drawing, by where it stands in dp.
- `shows`, `pixelsOf`: whether any pixel of a drawing is exactly a palette color, and where those are.
- `drawnWhole`: draws a screen in a `TestWindow`, or `asPage` in the room a page gets there, at a font size and one
  pixel per dp, and fails on anything it shows only in part: clipped by anything but a list scrolling up and down,
  squeezed to no size, under the camera's cutout or the side buttons, or a text cut short, running past its box or
  broken inside a word. A page a pager keeps out of view is not on show. Pass `check` to look at more in the same
  drawing, instead of sweeping the same pages twice.
- `TestWindow`: the windows screen tests draw in, each with its insets: a phone upright and with its keyboard open, on
  its side either way, a small phone on its side, the smallest upright and on its side, half of a split screen upright
  and on its side, a seven-inch and a ten-inch tablet, and a foldable open. `middle` is the
  point to touch for a tap in one.
- `inEveryWindow`: a check on each of some pages in every `TestWindow`, at the normal and the largest font size, in
  every language, with a name for each drawing.
- `wholeInEveryWindow`: each of some pages `drawnWhole` in the room a page gets in every window, as `inEveryWindow`
  names them, after what `open` does. With a `check`, looks at more in each of those drawings.
- `SampleTab`, `SampleFrame`, `SAMPLE_PAGE`: the tab frame with three tabs, shown or hidden, around a page of the test's
  or an empty one with that test tag, as an app would fill it.
- `pageRoom`: the room a page gets in a window at a font size, inside the tab frame, in whole dp rounded down.
- `SETTLING_FRAMES`: two seconds of frames, enough for all motion but the celebration and the sky's opening; pass it as
  `frames` to `nodesDrawn` or `whereDrawn` to read a screen once what it set going has run, such as a scroll into view.
- `MIDWAY_FRAMES`: frames into a page's slide, well before its end.
- `FRAME_NANOS`, `runOn`: one frame at 60 a second, and drawing frames on from a time on a scene's clock, for a scene
  kept on screen across steps. `runOn` stops once nothing moves (a `delay` is no motion: end it with `advance`), and
  closes every image it is given or draws except the one it hands back, so read an image before passing it in.
- `settle`: draws a scene kept on screen until what the last step set going has settled, handing back the time for the
  next step.
- `touch`: a finger on a scene kept on screen: a tap, or a drag lifted still moving, so what it drags flings on.
- `finger`: one thing a finger does at a point, for `touch` and `AppScene`.
- `performNamed`: does what a screen reader calls by name, of a node or of the nearest one around it that has it.
- `tapOn`, `doubleTapOn`, `tapAt`: a finger's tap, or two quick ones, at the middle of a node of a scene kept on screen,
  or a tap at a point of it.
- `playUntil`: draws frame after frame until something holds, such as a picture that plays at its end.
- `assertPlaysAndRests`, `assertStandsStill`: what both apps' tours are held to: a picture plays for so long and then
  rests, and with less motion it stands still and has no button.
- `showcase`: the frame of the one such picture on a scene.
- `offers`: whether a screen reader finds a text of the resources on a scene, such as a button.
- `swipeToNextPage`: a finger's swipe to the next page of a pager in a phone's window, and what it does settled.
- `tapText`: a tap on a text of a scene kept on screen, such as a row or button, and what it does settled.
- `tapTopmost`: the same on the topmost layer that shows the text.
- `tapInPullDown`: a tap on an icon in a page's pull-down, which it opens first if closed; on `AppScene` too.
- `pressBack`: presses the one Back on a scene kept on screen and lets it settle.
- `topmost`: the node showing a text on the topmost layer of a scene, such as a page still sliding in.
- `type`: types into a text field of a scene, after a text already in it.
- `nodeNamed`: the one node a screen reader calls by a name, such as an icon alone.
- `nodeShowing`, `nodesThatCan`, `perform`, `performOnly`, `SemanticsAction`: on a scene kept on screen, the first node
  showing a text, the nodes a screen reader can act on in a way (expand, collapse, tap), and that action done on a node,
  or on the only one that can.
- `keepsScreenOn`: whether the phone's screen stays on while a node shows; on `AppScene` too.
- `heard`: every text and description a screen reader finds on a scene kept on screen, without what a picture hides.
- `boundsOf`, `middleOf`: where a screen draws a node, and its middle, such as a button's text, to pass as `tap` to
  `themed`.
- `middle`, `firstWord`: the middle of a node's bounds, and a point on the first word of its text drawn left to
  right, such as a term it starts with, for a `tap` or `tapAt`.
- `TestInsets`, `clearAcross`: what a test window's status bar, camera cutout at either side, navigation bar
  (gestures or three buttons below, or buttons at the side) and keyboard take, and what is left clear of the camera
  and the buttons.
- `LARGEST_FONT`, `FONT_SCALES`: the largest font-size setting a screen has to hold, and the normal size with it.
- `inEveryLanguage`: `inLanguage` in English, Hebrew and Yiddish in turn.
- `read`: what a composable gives, such as a text, read once off screen.
- `composed`: composes something once off screen and hands back the last value it kept, such as a size once drawn.
- `whileComposed`: composes something off screen and hands back what a step makes of it while it is still there, on the
  thread Compose tidies its scenes on.
- `advance`: moves the clock of a scene's delays, a `UnconfinedTestDispatcher` of kotlinx-coroutines-test passed to
  `whileComposed` or `drawingApp` as `waits`, and ends each delay that is over by then. Without one they stand still.
- `headingsDrawn`: every text a screen reader takes for a heading.
- `textsDrawn`: every text a composed screen places, at once or some frames on, to check a piece is on it.
- `string`: a resource's text in the language the test is in, its placeholders filled if given, to compare with what
  `textsDrawn` found.
- `placedNodes`: every node of a scene's semantics placed on screen, what `nodesDrawn` reads, or merged as a screen
  reader has them, what `heard` reads.
- `startingALine`: the texts of a kind that no other stands before on their line, on the layer on top, such as a time
  that fell under its row's title.
- `CLOCK_TIME`: the pattern of a time's digits, to find the texts that show one.
- `texts`: every text a scene kept on screen shows now, such as after a tap.
- `nodesDrawn`, `textsOf`, `descriptionsOf`, `layoutsOf`: what a check reads from each node of a composed screen's
  semantics, each piece placed on screen, at a font size, in a direction and in a `TestWindow` or its page's room,
  some frames on, such as whether a button scrolls; and one node's texts, content descriptions, and text layouts as
  drawn.
- `isDescribedFrom`: whether what a screen reader says of a node starts with a text, as a day's square does with its date.
- `scrollers`: the nodes around a node that scroll one way, nearest first, such as a pager across or a page down.
- `scrollsUpAndDown`: whether a node scrolls up and down, holding more than its view.
- `scrollPageBy`, `scrollToFoot`, `pageScroll`: scrolls the page on top of a scene, by so much or to its foot, and reads
  how far down it is.
- `scrollDownBy`: scrolls one list down, such as a sheet's over a larger page.
- `tagged`: whether a node carries a test tag.
- `whileInWindow`: `whileComposed` in a `TestWindow` or its page's room, for several looks at one drawing.
- `whereDrawn`: where a screen draws two groups of nodes, such as a page and its tabs, leaving out the pages a pager
  keeps aside. Also on a scene already on screen.

### `ui/src/jvmTest/kotlin/app/fortyseah/ui/TestSupport.jvm.kt`

- `lockAfterAway`: locks the app as she would, by leaving it long enough.
- `textsOn`, `assertShown`: every text on a setting card's page, and a check that it shows some.
- `nextStep`: goes on from the setup question on screen, as its button does.
- `pickMinhag`: opens a minhag's group and taps it there, in Settings or in setup.
- `withCustomOfHerOwn`: a model on Custom, with a rule and a nightfall she set herself.
- `pastFirstRun`: a model with every setup question answered, in Brooklyn unless it has a place, so the tabs show.
- `finishSetup`: goes through what is left of setup and gives its steps, for a test of what it asks.
- `startedLater`: the app as it starts on a phone in use a minute after the last save, as after an update.
- `appOn`: the app on a `SharingTestPhone`, past its first run unless told not, whose syncs and waits run in virtual
  time.
- `shares`, `line`: the app's `Sharing`, and what the Sharing page says first.
- `openSharing`: opens the Sharing page, or one after it, as from Settings.
- `press`: presses the round button.
- `drawnStill`: `drawingApp` once it has settled, with every delay standing still.
- `withPastPeriod`: a model with one past period saved on a date, as the Past periods card saves it, and confirmed.
- `pressBack`: draws the app and presses the phone's Back once, telling whether the app left it to the phone; a step
  can run while the gesture is held.
- `drawingApp`: `:screenkit`'s, of 40seah for a model.
- `TodayShot`, `EntryShot`: Today, and the entry screen on a model's open entry or another draft, which do nothing
  when tapped.
- `waiting`: the one entry saved and waiting to be confirmed.
- `sampleModel`: the sample history, or another, in Brooklyn, on a phone whose clock reads a given time.

### `luach-ui/src/jvmTest/kotlin/app/fortyseah/luach/ui/TestPhone.kt`

- `TestApp`, `TestPhone`: the zmanim app on one phone in Brooklyn, opened, opened again, or past its first run;
  `comesBack` leaves it and comes back.
- `isRead`: whether anyone reads the `TourCompass` a test turns.
- `goesByMagenAvraham`: has it go by the Magen Avraham where the Gra's is later, for a zman over by his shita alone.
- `goBy`: has it go by one shita of a zman, by its key.
- `goByHeightOf`: has it go by a town and its height.
- `readTheCityList`: has the city list ready, so that a page on screen reads a height from it by itself.
- `bySeaLevel`, `byHeightOfTzfat`: the two that netz and shkiah can go by in Tzfat, as he reads them.
- `onScreen`, `onSheet`, `onPageOf`: that app on screen while a test works it; with the sheet of a zman open; with the
  page that sets it open.
- `assertNoPageOpen`: no page is open over Today.
- `named`: draws a page with the app's own names of the zmanim, as every one of its screens has, nothing moving unless asked.
- `showing`: one of its pages, for `named`.
- `LuachScreenshots`: the tests that draw this app, `app` for a model in every look, nothing moving, on a `WHOLE_PAGE`
  if asked; `risen` raises a sheet whole, and `timesAtTheEnd` checks that every time on a page stands at the end of its
  row.
- `LONG_LEARNING`: a day whose three perakim of the Rambam have as long a name as they ever do.

### `ui/src/jvmTest/kotlin/app/fortyseah/ui/checks/SourceScan.kt`

Tests that read the project's files go in this package: they are a test run of their own, `:ui:jvmChecksTest`, so that
a change to one app does not draw the other's screens again.

- `SourceScan`, `root`, `kotlinFiles`, `code`, `comments`, `Comment`: reads the project's own sources, for the tests
  that check how code is written and what the app declares, such as `DesignRulesTest`, `UnusedImportsTest`,
  `HelpersDocTest`, `ConfigChangesTest` and `VersionsTest`.
- `file`, `firstGroup`: the project's file at a path, and a pattern's first group where it first matches in one.
- `packageOf`: the package a Kotlin file declares.
- `lineHits`: each hit in a file's lines, as `path:line: hit`, for a test's failure message.
- `files`: every file under a folder, leaving out build output and hidden folders, as Gradle's input trees do.
- `path`: a file's path under the root or a folder, with forward slashes, as those tests report it.
- `mainFolders`: a module's source sets that ship (`commonMain`, `jvmMain`, Android's `main`).
- `androidManifests`: each Android app's manifest, beside its folder of resources.
- `screenModules`, `screenFolders`: the modules that hold screens, shared pieces and text, found by their
  `composeResources` folder, and each one's folder for its own package, as its build file's `namespace` names it.
- `repeated`: what occurs more than once in a list, such as a text key in two modules.
