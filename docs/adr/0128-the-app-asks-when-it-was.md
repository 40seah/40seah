# 0128. The app asks when it was

- Status: Accepted, amended by [0164](0164-days-with-no-bedikah-and-one-after-sunset-by-each-sefer.md)
- Date: 2026-12-28
- Amends: [0120](0120-a-mikvah-may-be-entered-before-its-night.md) (which nights a mikvah is asked about, and the room
  the foot takes) and [0027](0027-booklet-bedikah-and-shailah-rules.md) (a tick after sunset), and in part
  [0014](0014-screens-theme-and-languages.md) (when an entry counts down),
  [0029](0029-hefsek-and-mikvah-are-entries-of-a-day.md) (the day of a hefsek or mikvah entered late),
  [0074](0074-one-source-of-truth-for-every-calculation.md) (the day a bedikah is checked off for) and
  [0123](0123-a-day-lasts-until-its-own-sunset.md) (which day's bedikos Today shows, and which can be checked off)

## Context

After Shabbos or Yom Tov she writes down what happened while she could not use the phone. The app took the moment of
the tap instead: a sighting of Shabbos morning entered on Motzei Shabbos was of the night, a hefsek of Friday was of
Shabbos, and a mikvah of Friday night was of Motzei Shabbos. What is worked out from the entry was then wrong, and the
countdown saved it so by itself.

A bedikah checked off after sunset was saved at the tap too (ADR 0027), so it did not count for its day. From midnight
Today showed the bedikos of the new date, before they may begin, and one tapped then counted for no day.

The owner decided on 28 December 2026 that where the app cannot know when a new entry was, it asks.

## Decision

- **The engine alone says whether to ask, and which answers there are.** `Snapshot.whenWasIt` gives a `WhenWasIt` for
  a new entry's type, and the entry screen only shows it. Shabbos and Yom Tov in a row are one stretch
  (`HalachicClock.restWindows`), by the city of the entry. It is asked about from its end until midday of the next day.

  | New entry | When it asks | Her answers |
  |---|---|---|
  | A hefsek that is due | After Shabbos or Yom Tov | Each day it can be of, from the eve on, but none whose time was over before the sighting |
  | A mikvah that is due | After Shabbos or Yom Tov; else by day after mikvah night, as before (ADR 0120) | Each night it can be of, from the first of the stretch to tonight, but not the night of Yom Kippur or of a Tisha B'Av that puts mikvah night off (`SeparationRules.fastsOn`) |
  | A sighting, shailah, bedikah, birth or miscarriage | After Shabbos or Yom Tov | Now, or Earlier |
  | A bedikah in the seven days, or a shailah about one | After that day's sunset, until the next day's may begin, on any day | Its time that day |

  With only one day or night it can be of, it does not ask. Nor does it about a pregnancy or the end of nursing, or a
  shailah asked from the week page about a day that is not over, which is of now.
- **A button for each answer, in place of Submit.** One tap on a day, a night or Now saves. Now shows the time it saves,
  with its date once that is past. Earlier opens the day and then the time, and she presses Submit. For a bedikah after
  sunset the time opens by itself, under the day it is of. Over the buttons it says "When was it?", but for a mikvah,
  whose night can be still ahead, "Which night is this for? A tap saves it", as before.
- **The foot takes the room of its answers.** They can stand one under the other, so the least room in which the foot
  stays pinned (ADR 0120) grows with each; in less it scrolls after the entry.
- **Nothing saves by itself while it asks.** No countdown runs, and leaving the app does not save (`EntryDraft.asked`).
  A time she set herself is not asked about again; the day of a hefsek and the night of a mikvah are.
- **What is saved.** Now is the moment she pressed the button that opened the entry, however late she answers. A hefsek
  or mikvah takes the usual time of its day or night (ADR 0029). Anything else has the time she gives.
- **Today's bedikos are of the day that ended until the next day's may begin,** at sunrise or dawn by her settings
  (`Snapshot.bedikahDay`), and the week page goes by it too. From that day's sunset the count line is of the next day,
  so over the bedikos the Today screen says which day they are of, by its date: "Day 5 · Tue, Dec 8". The week page calls
  a day Today only while an entry made now is still of that date (`SevenDay.isToday`), as a rule until midnight.
- **A bedikah checked off after its day's sunset is saved at its usual time that day,** the time its reminder goes by,
  and not at the tap (`Snapshot.bedikahOver`). Done on a reminder does the same. Before sunset it is still saved at the
  tap. A shailah asked about one from the week page goes by the same time. The mark "after sunset" is left for one whose
  time she set so herself. One due after an onah is still saved at the tap, also after Shabbos.
- **A day's bedikos cannot be checked off before they may begin** (`DayState.bedikosAhead`). The card's round button
  still goes by whether the day has begun (`DayState.isFuture`).
- **The time is called that of the press only while it is.** Once she sets another, the entry screen no longer says
  "Time is when you pressed the button."

## Consequences

- After Shabbos or Yom Tov an entry needs her tap where the countdown would have saved it, and one she leaves
  unanswered is not saved.
- A bedikah done after sunset and checked off on Today is saved as done in its time. If it was not, she opens it and
  sets the time.
- No saved entry counts differently, so `Engine.RULES_NUMBER` stays 7. Bedikos already saved after sunset stay as they
  are.
- Help says that the app asks, and when a bedikah is saved.
- `WhenWasItTest`, `SnapshotTest`, `AppModelTest`, `AskedEntryScreenshotTest` and `TabsScreenshotTest` hold this.
  ADR 0120 names `AskedEntryScreenshotTest` by its name until now, `MikvahEntryScreenshotTest`.
