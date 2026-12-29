# 0109. The calendar shows holidays, all of them KosherKotlin's

- Status: Accepted, amended by [0111](0111-help-explains-the-calendars-holiday-marks.md),
  [0112](0112-the-month-calendar-in-a-module-of-its-own.md),
  [0113](0113-the-calendar-never-scrolls-and-its-times-always-show.md) and [0121](0121-kosherkotlin-first.md)
- Date: 2026-12-26
- Amends: [0021](0021-calendar-sheet-and-quick-settings-strip.md), [0036](0036-one-tap-and-shared-controls.md),
  [0032](0032-kosherkotlin-types-in-the-engine.md)

## Context

Nothing on the month said that a day is a holiday, least of all with only the civil dates shown. The app also kept its
own list of Yom Tov, `YomTov`, with a name for each in three languages, and its own list of the parshiyos' names.
KosherKotlin has all of these, and every other holiday and fast. The owner asked for both to change on 26 December
2026: a holiday that can be seen while the calendar stays clean, and no list or name of ours beside the library's.

## Decision

- **A picture, then a line.** A holiday's first day has a small picture over its number, and its other days a line:
  thick on Yom Tov, thin on Chol Hamoed and Chanukah. A new week starts with the picture again. Tishah B'Av has the
  thin line alone. The marks are in the color of the day's number, with no words and nothing in the key.
  `holidayMarks` works them out, and `DaySquare` draws them. A square too short for the picture has the line in its
  place.
- **Named on the day card.** The card names whatever the day is, Rosh Chodesh and the fasts with no mark included
  (`holidayText`), and a screen reader says the name on a day that is marked.
- **Candles in the strip.** They go from the pictures (outlined) to the times too (filled) to nothing (plain), and
  start at the pictures: `HolidayLevel`, kept as `calendar-holidays`. They are in the strip alone, not in Settings, and
  no page explains the marks: a tap on a day names its holiday. The strip has no text now, and its three
  switches are one piece, `LevelIcon`, where ADR 0036 left the two icons a control of their own.
- **The times are the clock's.** At the foot of a square are candle lighting before sunset, or when Shabbat or Yom Tov
  ends: `HalachicClock.restTimeOn`, by the same rules, place and settings as the Zmanim tab. Candles lit at night,
  from one day of Yom Tov to the next, are not shown, nor any time where the sun gives none. Screens read it from the
  snapshot. Where a square has no room for a picture and a time, the picture gives way to its line; the time is left
  out only where it does not fit even so, as on a very small screen or with very large text.
- **The day is the library's.** `CalendarDay` holds KosherKotlin's `JewishCalendar` and reads every fact from it: the
  Hebrew date, the holiday by the library's own number, whether melacha is forbidden, and the parsha. `YomTov` is
  gone. What the rules asked of it, whether the day is Yom Tov, they ask of the library's `isYomTovAssurBemelacha`.
- **So are the names,** in English, or in Hebrew letters for Hebrew and Yiddish, as the library spells them. Our own
  sentences follow it: "Tishah B’Av". The one table of ours goes from the library's number to a picture
  (`holidayPicture`).

## Consequences

No answer about her days changes: `KosherJavaOracleTest` compares the holiday, Yom Tov and the rest days with
KosherJava, in Israel and abroad, and the rules' tests stay as they were. A name the library changes changes here with
the update, and a holiday it adds is named on the day card with no work of ours. The library's Rosh Chodesh spells a
month its own way, "Teves", beside the app's "Tevet".
