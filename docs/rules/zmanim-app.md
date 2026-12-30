# The zmanim app's own rules

Source: ADRs 0126, 0127, 0132, 0133, 0135, 0139, 0148, 0149, 0156, 0157, 0160, 0165, 0166 and 0171, PRIVACY.md
"Zmanim & Jewish Calendar".
`SharedModulesTest`, `PermissionsTest`, `LuachPaletteTest` and `ZmanNamesTest` check part of this.

Zmanim & Jewish Calendar, "Zmanim" under its icon, shows the zmanim of a day and the Hebrew calendar. Its user is "he" in
code comments, documents and texts.

## What it is built from

- Its own modules, `luach-ui` and `zmanimApp`, are built on the shared modules alone. They never depend on `engine`,
  `data` or `ui`, and hold nothing of 40seah's: not its subject, its words, its colors or its icon.
- What it needs of 40seah's code is first moved to a shared module, never copied.
- Its model is `LuachModel`, and `LuachSetting` lists what it keeps on the phone.

## `zmanim` works out everything it shows

- What today is (`CalendarDay`, `Observances.kt`), what the sun does that day (`HalachicClock.sunDay`), each time by its
  shita and the minute it is told to are all worked out in `zmanim`. A screen puts the answers in order and gives them
  words.
- Whose shitos he goes by is `ShitosKeeper`'s to say (ADR 0135). Every list of times takes its `clock` and `shitos`.
- Only netz and shkiah, and what is told as either, may go by his town's height: `DayZmanim`'s `seenSunrise` and
  `seenSunset`. Every other time is counted from the level ones, but for Chanukah candles 20 minutes after shkiah, and
  one some minutes from shkiah says that it is by sea level (ADR 0156).
- Everything on Today, the cards of its banner, which one leads and each tile's fact, is in what `HalachicClock.today`
  gives, and a zman's sheet in `zmanSheet` (ADR 0139). A new card or tile starts there, with its case in `TodayTest`.
- When an alert rings is what `HalachicClock.rings` gives, for the page, New alert and the phone's alarms, and none is
  on Shabbos or Yom Tov (ADR 0148).
- Which way one faces for davening is `Place.facing`'s to say. The phone only tells which way it points
  (`PhoneCompass`), whether it may be off is `CompassCheck`'s to say, and the page draws them (ADRs 0157, 0165 and
  0171).
- No time is made up. A time the day does not have says why, and where the sun does not set or rise the page sends him
  to a rav (ADRs 0127 and 0132).
- The app tells and does not rule: Help gives its sources, and a shita the library warns of is shown with that warning
  (ADR 0135).

## Its tour

- It plays the app's own pages on a made-up day (`TourDay`), and never reads, asks for or saves anything of his (ADR
  0166). When a screen's steps change, so does the `TourPage` that plays them.
- Its frame is `shell`'s, which 40seah's tour stands on too.

## Its home screen widgets

ADR 0160 says why.

- A widget works nothing out. A fact it lacks goes into `AtAGlance`, and its words into `faces`.
- They are drawn with Android's own `RemoteViews`. No library that brings a permission, as Jetpack Glance does.
- The names of the classes `NextZmanWidget`, `DayZmanimWidget` and `ShabbosWidget` never change: the phone finds by them
  the widgets he put up.
- Their alarm never wakes the phone, and is set only while a widget is up.
- They have no settings of their own.
- Their text is never under 12 dp, an AM or PM included. A text that grew with the phone's own text size would be cut in
  a small widget, so this least is in dp. The 8 dp in `widget_sizes.xml` are only for a room lower than any in Android's
  own table. The app sets every size; Android's own fitting is never used.
- Before a text gets too small, what matters less is left out.
- No text or picture is faded by alpha: what has passed is in `widget_muted` on a card and in `SkyInk.muted` on a sky.

## Words and look

- A zman's English name is this app's own, "Sof zman Krias Shema", written once in `ZMAN_NAMES` (`LuachTexts.kt`) with
  the short one a tile has. Every screen asks `zmanName`, a tile `tileName`, and `zmanText` says how one is found
  (ADRs 0132 and 0139).
- Its colors are `luachPalette` and, on the banner and the widgets, `SkyColors`, never 40seah's. `colors.xml` repeats
  those of a widget's card, which the phone turns dark by itself. A new one has to pass `LuachPaletteTest`, which holds
  that file to the palette too.
- A row's time stays at the end of its row, and a long name wraps beside it: `valueAtEnd`, or `titleWraps` on a
  `RowFrame`.
- What he does to a tile with his finger, a screen reader can do by name.
- Nothing has to be discreet. Its label, its icon and what shows on a locked phone may say what it is for.

## Privacy

- It cannot send anything. It has no `INTERNET` permission, and the manifest takes it out even if a library asks for it.
  Nothing that needs a network goes in.
- It asks for approximate location and, for his alerts, to notify, to ring at the exact minute and to start after a
  restart (ADR 0148). His widgets use the exact minute too (ADR 0160). Another permission needs the owner's word first.
- It is neither backed up nor copied to a new phone.
- PRIVACY.md has its whole policy in a section of its own, which changes with what the app does.
