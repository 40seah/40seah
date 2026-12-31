# How the answers are worked out

Why 40seah has one calculator, where its fixed numbers are, and how it is built. The rules for changing it are in the
root [AGENTS.md](../../AGENTS.md), [engine/AGENTS.md](../../engine/AGENTS.md) and [40seah.md](../rules/40seah.md). This
page has the reasons, and what is easily undone by mistake. The times themselves are on [zmanim.md](zmanim.md).

## One answer to each question

- **Screens, reminders and notifications ask one place, `Engine.snapshot`.** Seventeen places once worked out days,
  deadlines and counts of their own, and they disagreed. By the Chassidish minhag a sighting a few minutes after sunset
  counted for the day before, and Today then called that same evening day 2.
- **The caller gives no range of dates.** The snapshot picks its own, so no screen can get another answer by asking for
  too short a stretch. Only the reminders say how many days ahead they need.
- **The compiler refuses the calculators' raw parts elsewhere** (`@EngineOnly`), so that nobody has to notice it in a
  review. Tests may use the parts, to check the answers.
- **Everything is worked out again from the entries each time, never read from a stored answer.** She may enter, change
  or delete something from long ago, and a rule may change. The range only cuts what is given back: the whole history is
  always read, since vestos depend on old periods. This has to stay fast, and `SpeedTest` holds five years to a budget.

### Not every "today" is the same day

These differ on purpose. Do not make them one.

| Question | The day changes |
|---|---|
| The count until the hefsek, after a first sighting | At sunset, or some time after it, by her minhag (`dayOf`) |
| That count after anything else, the seven clean days, vestos and the Hebrew date | At sunset |
| The name of the day on Today (`DayName`) | At midnight, as people speak |
| The card that lists an entry with a time | At midnight, so that its date and time read right together (`entryDate`) |

Shabbos and Yom Tov are named so from candle lighting until they end. Which day a bedikah is for is on
[hefsek-to-mikvah.md](hefsek-to-mikvah.md), and what happens where the sun sets after 12 AM on [travel.md](travel.md).

## What is fixed, and what is a setting

- **Only a rule that nobody disputes is to stay fixed in code.** Some others still are: those the owner fixed until they
  become settings, and those kept as they were. Their rows in [presets.md](../presets/presets.md) are named "Fixed in
  code" and say which. A minhag that holds otherwise first needs the setting.
- **A fixed number still comes from the settings the calculator is given** (`HalachicSettings.fixed`), and is never
  written where it is used. A minhag that needs another can then have it with no change to the calculator. The numbers
  are not on Custom's page and are not stored, so as not to clutter it with what no one chooses.
- **Every minhag shares `FixedRules.SHARED` today.** If one ever differs, the words that name the number change with it,
  such as "seven clean days".
- **A number that only some options use is on those options,** and an option without one says null. A new option then
  does not compile until it says which. The calculator takes the number from the option.
- **Two rules with the same number keep two names.** Three times set a vest kavua and three misses uproot one, but these
  are two rules, and one may change without the other. Not all are apart yet: `uprootingMisses` also counts periods off
  a vest and intervals with no period.
- **Not every number is halachic.** The 14 days after which entries are taken to be missing, and the ten seconds before
  nightfall, are the app's own and say so. So are the bounds of the calculator's loops: they only stop a search, and are
  set far past what it is looking for. A bound that decides an answer is a mistake.

## How the calculator works

- **A class for each step,** in the order `TimelineCalculator` runs them. It was one class of over 2,000 lines, in which
  every step could change what another had found.
- **The steps may run more than once.** Some answers are needed before they can be known: which cycle is still open and
  so goes by where she is now, where she immersed, and whether a vest's onah moves the mikvah night ahead. A first pass
  finds these, and the calculator starts over with them. Do not patch the first pass's answers instead: the cycles,
  vestos and onahs after them depend on them too.
- **An entry that does not fit is kept, never refused or deleted.** A later entry may explain it.
  - A hefsek or a mikvah with no period before it changes nothing, and Today does not mention it.
  - A hefsek before its first day does not count, and is noted.
  - A mikvah with no seven clean days before it, or before the night after day 7, does not count. The clean days go on.
  - Another hefsek in the seven clean days, or after them and before the mikvah, begins them again.
- **Today shows one note at a time:** an open shailah, then a day 1 or 7 it asks her about, then the day to prepare,
  then the first in the order of `Caution`. Whatever is lower is hidden by what is above it, so think where a new note
  goes. On mikvah night a note about that night stands beside the question about day 1 or 7. None hides today's deadline
  for a hefsek or the time of nightfall on mikvah night.
- **The days ahead are shown as if each next step comes on time,** and every open shailah is answered OK. That is never
  saved, and past days show only what she entered.
- **When more than one bedikah after an onah is due, a required one comes before a reminder.**

## What the checks do not see

- `NamedNumbersTest` finds a bare number in the calculator, the facts, `Timeline.kt`, `Place.kt` and the zmanim module.
  It cannot tell whether a named one is halachic and belongs in `FixedRules`. It does not read `Engine.kt`, nor the rest
  of the `rules` folder, such as the options in `Settings.kt`.
- `SingleSourceTest` looks for certain names outside the calculators. A screen that compares two dates by itself to
  decide something passes it, so whoever reviews a change has to look for that.

## Where it is in the code

| What | Code | Tests |
|---|---|---|
| All the app shows about her entries | `Engine.snapshot`, `Snapshot` | `SnapshotTest`, `TodayViewTest`, `TintsTest` |
| Only the calculators work things out | `EngineOnly`, `gradle.properties` | `SingleSourceTest` |
| The fixed numbers | `FixedRules`, the options in `Settings.kt` | `FixedRulesTest`, `NamedNumbersTest` |
| The steps | The `calculator` folder, `TimelineCalculator` | `GoldenFixtureTest`, `PropertyTest`, `SpeedTest` |
| Entries that do not fit | `SeparationWalk`, `FlagKind`, `Caution` | `SeparationTest`, `TodayViewTest` |
| The name of the day | `DayName`, `dayName` | `SnapshotTest` |
