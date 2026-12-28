# 0129. A question before a hefsek is kept, and a bedikah that was not clean moves the hefsek

- Status: Accepted
- Date: 2026-12-28
- Amends: [0011](0011-halachic-engine-and-defaults.md) (what an answer of niddah counts as),
  [0022](0022-shailah-screens.md) (the word Stain, no shailah before a hefsek, which shailahs are open, and that the
  engine treats all alike), [0120](0120-a-mikvah-may-be-entered-before-its-night.md) (which open shailah holds the
  mikvah) and [0125](0125-the-wait-for-a-hefsek-is-an-outline.md) (when Today and a past day say she waits)

## Context

Before a hefsek the app offered no shailah at all, as a question changes nothing then (ADR 0022). So a woman who saw a
spot on day 6 had nowhere to write it. One entered another way, or an old one, was treated as any other: unanswered, it
held up her mikvah weeks later (ADR 0120), and answered niddah 14 or more days into her period it began a new one. A
bedikah that was not clean changed nothing in these days: the app went on saying "Hefsek today" after it, and one on
the evening of a hefsek began the days again as a sighting.

The owner decided the following on 27 December 2026. What the sefarim say of a spot in these days is under "Sources".

## Decision

- **A spot from before a hefsek is only kept.** Unanswered, it raises nothing, holds no mikvah and is not in the list of
  open shailahs (`Entry.aboutSpotting`, `SeparationWalk.shailah`). A spot in the clean days waits for the rav as
  before, and so does an unanswered shailah about anything else, or about nothing named, from before a hefsek.
- **An answer of niddah before a hefsek begins no period,** whatever it is about and however late it is, since she is
  niddah already.
- **The vestos stay as they were.** Blood on a bedikah sets a vest where the preset says so (`vestos.bedikah-blood`),
  and no other shailah does. One period can now have more than one flow, so the vestos go by the flow and no longer by
  the period (`Flow`, `SeparationWalk.bleeding`): blood is another flow after a hefsek, also one that did not count
  after all, as the bleeding had stopped, and 14 days or more after the flow before it began. No sefer was read on
  either: they are what the app did before, when each of these began a period.
- **A bedikah that was not clean moves the hefsek to the next day.** It belongs to the day a hefsek entered at that
  moment would (`FailedTry`, `Cycle.failedTries`), so one entered at 9 PM is of the day that ended. `Engine.status`
  gives the next day, and the reminders, the hefsek note before Shabbos and Today follow it.
- **After a hefsek on the same day it cancels that hefsek.** She waits for one again, from the next day. Nothing is
  deleted: both entries stay on the day, and with the bedikah deleted the hefsek counts again. One saved at the same
  moment as the hefsek cancels it too, the cautious side. A hefsek made later that day than the bedikah counts. Today
  says why another is needed (`Caution.HEFSEK_NOT_CLEAN`), with the day of the next. Today shows one
  caution, and that of a mikvah before its night, which is for her rav, is shown in place of this one.
- **In the clean days it is as before:** a bedikah answered niddah begins them again, and the hefsek for that may be the
  same day (Code of Jewish Family Purity, pp. 25 and 33 to 34). So it is too when she made another hefsek in the clean
  days and the bedikah cancels that one.
- **An answer is shown for what it does.** Before Niddah is saved the app said "Counts as a sighting". Where it is none
  (`AnswerPreview.isSighting`) it says that no new niddah days begin, and what comes next. `Snapshot.preview` works it
  out, by the shailah's own time however old it is, in place of `Engine.previewShailah` of ADR 0011.
- **The engine says which shailahs are open** (`Snapshot.openShailahs`). The list, the count on Today and the day card
  read it, where each used to look for entries with no answer.
- **Before a hefsek a shailah can only be Spotting** (`EntryChoices.beforeHefsek`), with no row for an answer. That goes
  by the entry's own day and time (`Snapshot.awaitedHefsekAt`), and follows when she changes them, also in an entry
  opened again. What she picked comes back when the time does. One saved before about something else keeps what it says.
- **Stain is called Spotting** in English; the Hebrew and Yiddish words stay כתם and פלעק. It is still saved as `stain`
  (`ShailahKind.SPOTTING`), so old entries, backups and shared calendars read as they did.
- **A little ring marks a day whose bedikah was not clean** (`DayTints.bedikahNotClean`, `drawNotClean`), on any kind of
  day, in the corner of its square under a holiday's line. It is a drawn shape, not a color alone, and Help names it. It
  is on the day whose card lists the bedikah: one at 1 AM is on the new date, though it was a try of the day before.
- **The day's card says what a shailah is about,** with its answer, so the ring is said in words too.
- **`Engine.RULES_NUMBER` goes up to 8,** so two phones that share a calendar on different versions ask for an update.

## Sources

- **The days before the hefsek go on counting.** They run from the day she became niddah, also after a stain (Shulchan
  Aruch and Rema YD 196:11), and blood seen later does not begin them again (Bneh Beisecha 14:4, p. 177).
- **A stain sets no vest,** even three times (Shulchan Aruch YD 190:54). Blood on a bedikah counts as a sighting there,
  and for Chabad in Kitzur Dinei Taharah 8:17.
- **Until she checks she is presumed to be still seeing,** also when it seemed to stop (Taharah Kehalachah 24, vol. 2,
  p. 622), so for Chabad too a spot in the wait does not move the haflagah. One answered niddah 14 days or more after
  the bleeding began is another flow, and as before the flow before it then sets no haflagah in onahs.
- **Some keep a second date** for blood seen after a clean night and day (Chut Shani 184, p. 48), also for a drop on a
  bedikah cloth (Minchas Ish 4:85 to 88, pp. 365 to 369). The app does so only after a hefsek or 14 days, as before.
- **That a bedikah not clean moves the hefsek to the next day has no source here.** It is the app's cautious choice, by
  the owner's decision above. `docs/presets/presets.md` has both as "Fixed in code", the same in every preset.

## Consequences

- An old unanswered spot from before a hefsek stops holding up a mikvah, and leaves the list of open shailahs.
- An old shailah answered niddah before a hefsek no longer begins a period, so past days and the onahs after them can
  change for those who have one.
- No other calendar changes. The answers for 500 made-up calendars, in every preset but Custom, were compared before and
  after: only those with such an entry differ. Their vestos are the same. Where a hefsek counts now that did not, blood
  after it sets its own vest, and for Chabad a haflagah is counted from it.
- `FlowsInOnePeriodTest`, `KavuaTest`, `ShailahTest`, `SeparationTest`, `TodayViewTest`, `TintsTest`, `AppModelTest`,
  `ShowingTest` and `ShailahScreenshotTest` hold this, and the fixtures `63` to `69`.
- The update does not name a spot or an answer of niddah as counting for another day (ADR 0124): they are still of their
  own day. It names a hefsek that is cancelled, or too early, or that counts, where before it was not so, and a mikvah
  after it. One is too early now when a sighting soon after a late answer of niddah begins the period in its place.
- When she forgot to enter a hefsek or a mikvah, the app still takes her to be waiting. An answer of niddah weeks later
  no longer raises the note that entries may be missing; a sighting does, as before.
- Not yet: in the days before a hefsek a bedikah that was not clean cannot be entered, as a shailah then can only be
  Spotting. Until a later change gives it an entry of its own, the rule acts there on entries saved before, and on one
  entered after that day's hefsek.
