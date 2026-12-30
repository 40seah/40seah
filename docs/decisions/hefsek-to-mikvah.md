# Hefsek, seven clean days, mikvah and shailah

What 40seah does from the day she becomes niddah until the mikvah, and why. Each minhag's rulings and their sources are
in one place, [presets.md](../presets/presets.md), under "Mikvah night" and "The hefsek and the seven days". This page
has what is the same for every minhag. The engine works all of it out, and the screens only show it.

## When something happened

- **Only a sighting needs its exact time.** A hefsek is of a day and a mikvah of a night, so neither asks for a time. The
  app saves each at the usual time of its day or night (`Snapshot.usualTime`).
- **A hefsek entered late is of the day that ended,** until the next sunrise. It is nearly always a late record of one
  made in time. For one really made after sunset she picks the next day.
- **After Shabbos or Yom Tov the app asks when it was,** until midday of the next day, since she could not write it down
  before. Two days in a row are one stretch. A hefsek offers its days, a mikvah its nights without the night of a fast,
  and anything else "Now" or "Earlier". With only one answer possible it does not ask.
- **Nothing saves by itself while the app asks.** One tap on a day, a night or "Now" saves. A countdown would save the
  moment of the tap, and everything worked out from it would be wrong.

## Until the hefsek

- **The five or four days count from the day she became niddah,** also after a stain (SA and Rema YD 196:11). Blood seen
  later does not begin them again (BB 14:4). After a sighting in the clean days or before the mikvah, the hefsek may be
  the same day (Code of Jewish Family Purity, pp. 25 and 33 to 34).
- **A first sighting after sunset** counts for the day before or the day after, by her minhag. Where the day before
  counts, it does so until Rabbeinu Tam's bein hashmashos, 3¼ of the 4 mil from sunset to nightfall. That is 58.5
  minutes where nightfall is at 72. Where the app has to guess the sunset, the day after counts: a leniency does not rest
  on a guess. For vestos it is always a sighting of the night (BB 9:2).
- **From her first deadline for a hefsek she is "Waiting for hefsek".** The calendar draws those days as an outline, so
  a late hefsek does not look like a long period. She is niddah in both, and no count changes.

### A spot, or a bedikah that was not clean

These are the owner's decisions, the same for every minhag.

- **A spot before the hefsek is only kept.** She is niddah already, so it waits for no answer and holds up no mikvah. An
  answer of niddah then begins no new period.
- **A bedikah that was not clean moves the hefsek to the next day.** It also cancels a hefsek made earlier that day or
  at the same moment; one made later that day counts. Nothing is deleted, so if the bedikah is deleted the hefsek counts
  again. No sefer was found for the next day: it is the cautious side.
- **In the clean days it begins them again,** and the hefsek may be the same day.
- **Blood after a hefsek, or 14 days or more after the flow began, is another flow,** with a vest of its own where such
  blood sets one.
- **Not built yet:** before the hefsek she cannot enter a bedikah that was not clean, as a shailah can then only be
  Spotting.

## The bedikos of the seven days

- **The app says nothing about them until she turns Reminders on.** Most women need no reminder and no question. Some
  are told by their rav to check on fewer days, and were asked every day for nothing.
- **She ticks the bedikos she wants to be reminded of,** morning and before sunset, for each day. It starts with day 1
  and day 7. If she leaves out one of those two while others stay ticked, she is told that both are required, and may
  leave it out.
- **Notifications are a second switch,** also off at first. Turning Reminders off turns them off too.
- **The ticks change no count.** A bedikah she records counts whether it is ticked or not. A ticked day 1 or 7 with none
  recorded is asked about; a day between is only said to have none.
- **A recorded bedikah that does not count is always noted,** also with Reminders off, since on day 1 or 7 it can move
  mikvah night.
- **She is told sunset, also where a later bedikah counts.** Some minhagim count one after sunset after the fact. The
  app raises a missing day only once none can count for it any more.
- **Today shows the bedikos of the day that ended until the next day's may begin.** One checked off too late to count is
  saved at its usual time that day. If she really made it late, she opens it and sets the time.

## Mikvah night

- **On Yom Kippur or Tisha B'Av it moves to the next night.** On Shabbos or Yom Tov it stays, and so it does the night
  after. The app then says when to prepare, by her minhag.
- **An onah she keeps can fall on mikvah night.** Whether the night then moves, or they stay apart that night, is by her
  minhag.
- **A night moved for an onah may fall on Friday night,** since she could not immerse earlier (Rema YD 197:2; BB 18:4 to
  5). Yom Tov night goes by her minhag.

### Entering the mikvah

- **On the day of mikvah night she may enter it before she leaves.** It counts from nightfall where she is that evening,
  and until then nothing changes. If she does not go, she deletes it or changes its night.
- **On a later day, from dawn until nightfall, the app asks: last night or tonight.** It cannot know, and a wrong guess
  would permit her a night early or keep her apart a night too long.
- **Before mikvah night an entry is most likely a mistake.** In the seven days it does not count. Once they are over and
  the night is postponed it counts at once, and the entry page says so first.
- **A mikvah up to ten seconds before nightfall counts as at nightfall.** This is about the app's own arithmetic, not a
  leniency: nightfall can move by seconds when the zmanim are worked out more exactly.

## A shailah that waits for an answer

- **She stays apart until the rav answers,** also when she asked while permitted (Code of Jewish Family Purity, p. 24).
- **It holds the mikvah too,** whether she entered it ahead or at night. If the answer is OK she is permitted from that
  mikvah on. This is the cautious side, and one rule is clearer than two.
- **Another sighting ends the wait of a shailah asked in that count,** but not of one asked while permitted.
- **Today names the open shailah by its date,** and a tap opens it, so an old one she forgot can be found. A spot from
  before a hefsek is not one of them.

## Where it is in the code

| What | Code | Tests |
|---|---|---|
| The count, a hefsek cancelled, a mikvah that counts | `SeparationWalk`, `Cycle` | `SeparationTest`, `ShailahTest`, `FlowsInOnePeriodTest` |
| Which day a bedikah is for, and a missed one | `SevenDayBedikos`, `bedikahDate`, `MissingBedikah` | `SeparationTest`, `SephardiPresetsTest` |
| The bedikos she ticks | `BedikahPlan`, `BedikosCard` | `BedikosCardTest`, `RemindersTest` |
| When it was, and which night | `Snapshot.whenWasIt`, `Snapshot.mikvahNights` | `WhenWasItTest`, `MikvahEnteredAheadTest` |
| An open shailah | `Snapshot.openShailahs`, `Cycle.mikvahHeld` | `OpenShailahTest`, `OldShailahTest` |
| The wait for a hefsek on the calendar | `Timeline.separatedSpans`, `Tint.AWAITING_HEFSEK` | `TintsTest`, `ContrastTest` |
