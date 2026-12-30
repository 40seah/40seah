# 0074. One source of truth for every calculation

- Status: Accepted; amended by [0082](0082-the-open-cycle-follows-where-she-is-now.md), amended by [0091](0091-one-location-and-every-entry-confirmed.md), amended by [0119](0119-a-reviewer-for-each-kind-of-fault.md), amended by [0123](0123-a-day-lasts-until-its-own-sunset.md), amended by [0128](0128-the-app-asks-when-it-was.md),
  amended by [0137](0137-the-agent-files-are-for-two-apps.md), amended by [0164](0164-days-with-no-bedikah-and-one-after-sunset-by-each-sefer.md)
- Date: 2026-12-20
- Amends: [0047](0047-a-sighting-after-sunset-counts-the-day-before.md)

## Context

A sighting a few minutes after sunset counts as the day before for the days before the hefsek (Bneh Beisecha 14:3,
the Chassidish value of `sighting-after-sunset`). Minutes later Today said it was the next day and "Niddah · day 2":
the calculator gave the sighting its day by that rule, while Today worked out the day of the moment itself with
plain sunset. An audit found seventeen such places outside the calculator: the screens, the calendar, reminders and
the entry screen each worked out a day, a count, a deadline or whether she was separated on their own, by sunset,
by the calendar date or by their own rules. The owner decided on 20 December 2026 that this is critical: every
calculation has one source of truth, with no hard-coded value where a setting or a shared result holds it.

## Decision

- **One engine call, one answer.** `Engine.snapshot` gives a `Snapshot` of everything the app shows about the entries
  at a place and moment: Today's view, the day's name and Hebrew date, each day card, the calendar's tints, the
  occasions reminders are about, the bedikos of the seven days, an entry's day and usual time, and the estimates for
  past periods. The engine picks its own ranges and runs once for each, so no caller can pass a range or inputs that
  disagree. Screens, reminders and notifications only turn its facts into words, colours and their own settings
  (which reminders are on, and how long before). The logic that sat in the screens' models (`todayView`, the day
  card's onahs and counts, the tints, the reminder schedule, the projection of the next steps) moved into
  `engine/.../facts/` with its tests. The owner approved this design on 20 December 2026, after three reviews kept
  finding places that worked a fact out again.
- **The compiler keeps it.** The engine's raw parts are marked `@EngineOnly`, an opt-in at error level: `Timeline`,
  `Status`, `Cycle`, `Period`, `VesesOnah`, `NextEntry`, `HalachicMoment`, `Engine.computeTimeline` and
  `Engine.status`, and the rule functions such as `classify`, `onahWindow`, `dayNumberOn`, `hefsekDeadline` and
  `dayOf`. Only the modules in `gradle.properties`'s `fortyseah.calculators` (zmanim, engine, testkit) opt in, and
  every module's tests, to check the engine's answers; so screen code that reaches for a raw part does not build.
  The planned zmanim app, which shares the zmanim module, lists itself there too. `SingleSourceTest` reads the
  same list and fails when other main code opts in or reads a `dayDate`, `isBeinHashmashos`, `heldUntil` or
  `earliestHefsekDate`. The rule is at the top of AGENTS.md and CONTRIBUTING.md,
  in the review checklist and the `review-pr` skill, and in engine/AGENTS.md for calculations inside the engine.
- **The day of a moment, for the counts.** `SeparationRules.dayOf` gives the Hebrew day a moment counts as in the
  days before the hefsek of a cycle. After a first sighting it is the day before, from sunset until the bein
  hashmashos `dayInDoubt` asks about, by `sighting-after-sunset` (BB 14:3); after a sighting in the seven days or
  before the mikvah, a stain, a birth or a miscarriage it changes at sunset (BB 14:4, ADR 0047). The cycle's first
  day and Today's niddah count use it, so they always agree. The seven days' count and vestos (BB 9:2) change at
  sunset.
- **The day's name on Today.** The date line names the day as people say it: the calendar's weekday, which changes
  at midnight ("nobody says it's Tuesday when it's Monday 9 PM"), except Shabbat and Yom Tov from candle lighting to
  nightfall, and Motzei Shabbat and Motzei Yom Tov from nightfall to midnight (`DayName`). The Hebrew date beside it
  changes at sunset, as a luach does. The owner decided this on 20 December 2026.
- **A bedikah's day.** `bedikahDate` gives the day of the seven days a bedikah is for: the calendar date she checked it
  off on, counting only before that day's sunset (`bedikahDeadline`; Shulchan Aruch, Yoreh De'ah 196:4). The ticks, the
  week page, the reminders and the missing-bedikah question all read it. This is the cautious reading, put to the owner
  on 20 December 2026; before, the question counted a bedikah after sunset for the next day. The source names the
  bedikah near sunset lechatchilah, not that one after it fails bedieved, and the Ovadia Yosef preset's notes count a
  moch dachuk kept into the night as day 1's.
- **An onah's bedikah.** An onah holds her separated until its bedikah only when it began and ended in one
  permitted period, as Today asked before; the calendar, the Shabbat notice and the reminders now follow the same
  rule (`onahsAwaitingBedikah`). An onah that spans the mikvah calls for no bedikah after it. The
  late-entry note the owner settled the same day (a hefsek or bedikah saved late is assumed done on time, with Undo)
  is still to be built, and will read its deadlines from the engine.

## Consequences

Nothing on screen changes but these. In the niddah days of a cycle begun by a first sighting, with the Chassidish
setting, Today's niddah count changes each evening at Rabbeinu Tam's bein hashmashos rather than at sunset, so a
sighting a few minutes after sunset no longer reads "day 2" right after it is saved. Today's date line keeps the
calendar's weekday until midnight, and names Shabbat, Yom Tov and the night after them. A bedikah after sunset no longer
answers for the next day's question. An onah that spans the mikvah no longer tints the calendar as waiting for its
bedikah. A day card lists a hefsek or mikvah under the day it is for, as the entry screen shows it: a mikvah at 00:30
under the evening before. A sighting that ends the seven days, mikvah night's evening and the end of the seven days now
go by the time zone the entry was made in, not the phone's, which differs only after travel. Every other screen shows
what it showed before, now read from the snapshot. A screen that needs a new fact gets it from the snapshot, added in
the engine.
