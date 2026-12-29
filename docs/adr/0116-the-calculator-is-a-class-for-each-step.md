# 0116. The calculator is a class for each step

- Status: Accepted; amended by [0152](0152-the-app-sets-every-vest-kavua-by-itself.md), where `KavuaFinder` keeps
  every pattern found and none is accepted
- Date: 2026-12-27
- Amends: [0080](0080-the-number-guard-covers-the-zmanim-time-folder.md),
  [0081](0081-the-number-guard-covers-the-engines-timeline-and-facts.md)

## Context

`TimelineCalculator.kt` was one class of 2,160 lines. It walked the entries, kept what sets vestos, found the vest
kavuas, worked out the onahs, moved a mikvah night for an onah and built the timeline, all over the same forty fields.
A review of the whole code on 26 December 2026 named it, with `AppModel.kt`, as where most of the complexity sat, and
[0114](0114-the-model-is-one-part-for-each-job.md) left it for a change of its own. The owner asked on 27 December
2026 for the split, with no answer changed.

## Decision

- **A folder for the calculation.** The engine's `calculator` folder, package `app.fortyseah.engine.calculator`, beside
  `rules` (the types and the settings) and `facts`. Every class in it is internal to the engine.
- **A class for each step.** `SevenDayBedikos` has the day each bedikah of the seven days counts for, the days that
  count as missed, and the question of one before sunrise. `SeparationWalk` takes the entries one by one and works out
  niddah, the seven days, before the mikvah and permitted, with each period's cycle. `VestRecord` is what the walk hands
  the vestos: the periods and findings that set them (`Source`), and where a pregnancy or a birth stops them (`Pause`).
  `KavuaPatterns` finds every pattern, and `KavuaFinder` keeps those accepted or set by themselves and follows each as a
  `SetKavua`. `VestosProjection` works out the onahs with their reasons, `MikvahNightOnahs` what an onah does on mikvah
  night, and `OnahBuilder` the onahs of the timeline.
- **What several steps ask has one class.** `Flows` (where each period's flow lies, and a haflagah's count in days or
  in onahs), `MonthDates` (the same day of the Hebrew month in the months after), `BeinonisCount` (the days of onah
  beinonis, and which is its second day) and `OnahWindows` (an onah's times at a place).
- **`TimelineCalculator` runs the steps.** It is still what `Engine.computeTimeline` calls. It makes the steps, runs
  them in the order they ran in, starts over as before (once when an entry was made elsewhere, and once when a vest's
  own onah moves the mikvah night still ahead), and puts the `Timeline` together from what the steps found.
- **Moved, not rewritten.** Each function is the lines it was. What changed is where a step reads another's: a call
  names the class that answers, and the few values two steps shared are handed over (`cycles.size` to
  `VestRecord.addSource`).
- **A step reads another's lists and never writes them.** A class shows a list as `List`, `Set` or `Map` over a field
  only it can change. `KavuaFinder` follows a `SetKavua` through the kavua's own `hit`, `expect`, `repeatOn` and
  `passedUnchecked`, which hold the lines that wrote its lists.
- **What was rewritten,** each to the same answer. To find a period's hefsek, `Flows` reads the cycles alone: the old
  code added the open cycle to them again, though the walk had already put it among them by then. `Flows` works out the
  flows when it is made, after the walk, where the old class waited for the first reader. The missed days are two
  values in `SevenDayBedikos`, where they were two sets filled in turn. The two places that start over call one local
  function, `again`. `hasOrZarua` lost a default no caller used.
- **What has another name.** `Item` is `EntryMoment`. `slot.window()` is `windows.of(slot)`. `isPaused(slot)` is
  `record.isPaused(slot)`, and `isPaused(slot, k)` and `datesPaused(slot, k)` are `k.pausedAt(slot)` and
  `k.datesPausedAt(slot)`. `reason.isDay31` and `reason.isSecondDay` are `beinonis.isDay31(reason)` and
  `beinonis.isSecondDay(reason)`, and `beinonisDays` is `beinonis.days`. `list.intervalAt(j)` is
  `flows.intervalAt(list, j)`. `findKavuahs`, `findPatterns`, `projectVestos`, `buildOnahs` and
  `flagOnahsOnMikvahNight` are `find`, `find`, `project`, `build` and `flag` of their classes, `blockedNights(kavuahs)`
  is `MikvahNightOnahs.blockedNights`, and `flagBedikosBeforeSunrise` and `bedikahDates` are
  `SevenDayBedikos.flagBeforeSunrise` and `dates`. The birth, pregnancy and blood on a bedikah parts of the walk are
  `VestRecord.birth`, `pregnancy` and `bedikahFoundBlood`. The bedikah entries and the latest entry's onah are values
  `compute` hands on.
- **The flags keep their order.** Every step writes the one set the calculator holds, in the order it did.
- **The number guard reads the folder.** `NamedNumbersTest` holds every file of `calculator` to what 0080 and 0081 asked
  of `TimelineCalculator.kt`: no number but 0 and 1 outside a constant in a companion.

## Consequences

- No answer changes, so `Engine.RULES_NUMBER` stays, and every engine test and golden fixture passes as it was.
- A rule is read and changed in the step it belongs to, in a file of at most a few hundred lines. `engine/AGENTS.md`
  says which step holds what.
- A branch from before this change has to move what it changed in `TimelineCalculator.kt` to the class that holds it.
- The engine is still one module. Cutting vestos and niddah into modules of their own is left for when another app
  needs one of them.
