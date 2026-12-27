# 0109. The calendar shows holidays, all of them KosherKotlin's

- Status: Accepted
- Date: 2026-12-26
- Amends: [0021](0021-calendar-sheet-and-quick-settings-strip.md), [0032](0032-kosherkotlin-types-in-the-engine.md)

## Context

Nothing on the month said that a day is a holiday, least of all with only the civil dates shown. The app also kept its
own list of Yom Tov, `YomTov`, with a name for each in three languages, and its own list of the parshiyos' names.
KosherKotlin has all of these, and every other holiday and fast. The owner asked for both to change on 26 December
2026: a holiday that can be seen while the calendar stays clean, and no list or name of ours beside the library's.

## Decision

- **A picture, then a line.** A holiday's first day has a small picture over its number, and its other days a line:
  thick on Yom Tov, thin on Chol Hamoed and Chanukah. A new week starts with the picture again. Tisha B'Av has the
  thin line alone. The marks are in the color of the day's number, with no words and nothing in the key.
  `holidayMarks` works them out, and `DaySquare` draws them. A square too short for the picture has the line in its
  place.
- **Named on the day card.** The card names whatever the day is, Rosh Chodesh and the fasts with no mark included
  (`holidayText`), and a screen reader says the name on a day that is marked.
- **Candles in the strip.** They go from the pictures (outlined) to the times too (filled) to nothing (plain), and
  start at the pictures: `HolidayLevel`, kept as `calendar-holidays`. The strip has no text now, and its three
  switches are one piece, `LevelIcon`.
- **The times are the clock's.** At the foot of a square are candle lighting before sunset, or when Shabbat or Yom Tov
  ends: `HalachicClock.restTimeOn`, by the same rules, place and settings as the Zmanim tab. Candles lit at night,
  from one day of Yom Tov to the next, are not shown, nor any time where the sun gives no exact one. Screens read it
  from the snapshot.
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
