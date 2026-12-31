# Travel, and when a day ends

Which place's times 40seah goes by when she travels, and until when a day lasts. The rulings and their sources are in
[presets.md](../presets/presets.md): "Times after travel" and "Seven clean days that end sooner after a trip" under
"Mikvah night", and "An onah and a trip to another time zone" under "The edges of the onah". This page says "by her
minhag" where only that table has the answer.

## The count and mikvah night

These are the same for every minhag, but for when she prepares.

- **The count still open goes by where she is now:** the hefsek deadline, the end of the seven clean days, and mikvah
  night with its moves and the day to prepare. A mikvah night left on the old place's clock would be wrong where she
  immerses. This is so for any move, also inside one time zone.
- **What is over stays as it was.** A mikvah is judged by nightfall where she immersed, and that count keeps those times
  wherever she goes next. A count that a later period ended keeps the times of where the hefsek was made. An entry's own
  check, such as whether a hefsek was after sunset, goes by where it was recorded.
- **The seven clean days may end sooner after a trip, and she makes up no hours.** The app does not remark on it.
- **One day of Yom Tov or two is by where she is.** Only when she prepares can differ, by her minhag, for a woman from
  Eretz Yisrael abroad.

## The onah of a trip

- **An onah ahead goes by sunrise and sunset where she is now,** and a sighting by where it was.
- **A trip can make an onah last longer, by her minhag** (`OnahAfterTravel`). For some, the onah she travels in lasts
  until it has ended in the place she left too; for some, only for certain vestos, or only where the trip cut it short;
  and for some, never.
- **An interval can go by two places, by her minhag:** where she is and where the sighting it is counted from was, until
  her next period and not only on the day of the trip. It then runs from the earlier beginning to the later end. It
  stays one onah even where hours between belong to neither place.
- **No hours are counted.** "Ended in both places" is the whole rule. Counting the hours she lost is another
  calculation, and can end sooner.
- **Time is added only at the end.** Apart from such an interval, the onah begins where she is, also if it began sooner
  in the place she left.
- **Only the vest itself is made longer.** An onah kept only because it is before a vest, and one that asks only for a
  bedikah, go by where she is.
- **The app shows no caution over a trip,** for an onah or for the seven clean days. The owner decided that in these
  rare cases she asks by herself. A case with no ruling goes by where she is.

### What counts as a trip

- **A move counts only if it changes the clock** (`onAnotherClock`), by car or by plane. Atlanta to New York is no trip.
  No sefer was found that names a distance or a number of hours, so do not add one.
- **A place counts only for an onah that was on when she left it,** there or where she is now. After a night at a stop,
  the onah goes by the stop and no longer by the first city. After a change of planes during the onah, both count. Where
  only a trip that cut the onah short counts, it must have begun where she is now.
- **A city left again within the hour was picked by mistake,** and never counts. The hour is the app's own number.
- **A place she left is kept for at least two days,** more than an onah lasts at any two places. Her next trip after
  that deletes it. During the first setup none is kept, since saying where she is for the first time is not a move.
- **She left when the app learned of it:** when the phone finds her in the new place or she picks it.
- **His phone works out her trip from the places of her entries,** never from his own moves. So it can learn of a trip
  later than hers, and until then show the onah ending sooner.

### What the longer onah changes

- **Everything reads one answer** (`VesesOnah.start` and `end`): Today, the calendar, the reminders and the bedikah
  after the onah. The Why on the day card names the place it ends or begins by.
- **Where two onahs overlap, Today names the one that ends last,** as she is apart until then.
- **An onah that begins by another place's time is called by day or at night by when it begins where she is,** and is on
  the card of that evening or day.
- **A bedikah in the added hours is in the onah,** and permits her once it ends. For uprooting a vest kavua the times
  are those of the place where the bedikah was made, so one made only in the added hours does not count for that.
- **Mikvah night does not move for the added hours.** It goes by which night the onah is of, not by how late it lasts.

## Until when a day lasts

- **A day lasts from sunset to sunset, whatever the clock says.** In the far north the sun can set after 12 AM, and
  until it does it is still the day before. Going by the calendar's date there put a sighting, a hefsek or a bedikah a
  day late, and every date worked out from it.
- **One function says which day is in progress** (`dayInProgress`): at night the calendar's date, and by day the day's
  own. Today's card, its button, the bedikos and the day to prepare for mikvah night go by it. Never take the calendar's
  date for the day.
- **An entry with a time is listed on its calendar date,** also when it counts for the day before. 12:30 AM on the 17th
  is on the card of the 17th. Beside the date of the 16th, that time would be read as a night sooner.
- **An onah and mikvah night are named by the evening they begin on,** also when they begin after 12 AM. It is "mikvah
  tonight" until that nightfall.
- **Motzei Shabbos is only a name and ends at midnight,** as people speak. Where Shabbos ends after 12 AM, the day is
  then called Sunday. No count goes by it.
- **Where the sun does not rise or set at all,** the app goes by fixed hours, and says that the times are approximate.

## Where it is in the code

| What | Code | Tests |
|---|---|---|
| Whose times a count goes by | `SeparationWalk`, `TimelineCalculator` | `TravelTest` in the engine |
| An onah after a trip | `OnahsAfterTravel`, `OnahAfterTravel` | `OnahAfterTravelTest`, golden fixtures 146 to 149 |
| The places she left | `PlaceLeft`, `CalendarModel.placesLeft`, `LocationRules.moved` | `PlacesLeftTest` |
| Which day and onah a moment is of | `HalachicClock.classify`, `dayInProgress` | `HalachicClockTest`, `SnapshotTest` |
| The date an entry is listed on | `entryDate` | `SnapshotTest`, `SeparationTest` |
