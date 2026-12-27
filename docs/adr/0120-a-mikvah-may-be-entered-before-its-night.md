# 0120. A mikvah may be entered before its night, and the app asks which night

- Status: Accepted
- Date: 2026-12-27
- Amends: [0029](0029-hefsek-and-mikvah-are-entries-of-a-day.md), and in part
  [0064](0064-pages-scroll-where-the-room-is-short.md) (one scroll level a page) and
  [0091](0091-one-location-and-every-entry-confirmed.md) (entries saved before are not repaired)

## Context

A mikvah pressed on Today was of the last night that began, and during the seven days it kept the press time. By day
that went wrong both ways:

- **On the day of mikvah night, before nightfall,** the press kept its own time, before nightfall, so it never counted.
  She stayed apart that night although the app had taken her entry.
- **On the day a postponed mikvah night moved to, before nightfall,** the press was taken as last night's, so she was
  permitted at once, a night early.

Some women enter it before they leave, so as not to forget. The owner decided on 27 December 2026 that this is meant to
work: before nightfall on the day of mikvah night an entry is tonight's, whether or not the night was postponed. On a
later day a press can as well be last night's, entered late, as tonight's, so the app asks. It is to be simple and
clear, with no pop-up, on the entry card itself.

## Decision

- **The engine says which nights she can mean.** `Snapshot.mikvahNights` (`MikvahNights`) gives tonight, the nights an
  entry made now can be of, and the nightfall it counts from while that is ahead. The entry screen only shows them.
- **On the day of mikvah night, tonight.** The card says "Tonight" with the date, and "Counts from nightfall" with its
  time. She stays apart until then. No countdown runs, since the entry is of something still to come: she presses
  Submit. A postponed night is the same on the day it moved to.
- **On a later day with no mikvah entered, from dawn until nightfall, it asks.** The card has a button for last night
  and one for tonight in place of Submit, and one tap saves. Nothing is chosen for her, and no countdown runs. "Night
  of" opens the calendar for an earlier night.
- **From nightfall until dawn, as before,** with the countdown. "Night of" says "Tonight" with the date rather than
  "Today", and "Last night" where it is that.
- **Before the date of mikvah night nothing changes.** A press then is most likely a mis-tap, keeps its time and does
  not count (ADR 0029).
- **A mikvah up to ten seconds before nightfall is at nightfall** (`FixedRules.nightfallAllowance`). An entry made
  early is saved at nightfall exactly, and when the zmanim are worked out more precisely nightfall moves: by up to 1.7
  seconds in Brooklyn and 7.2 in Reykjavik when the libraries changed (ADR 0105). Such an entry must not stop counting.
  This is about the app's own arithmetic, not a halachic leniency: the app shows nightfall to the minute, and never
  saves a mikvah of a night before the nightfall it worked out. `Engine.RULES_NUMBER` goes up to 4.
- **The entry page scrolls whole where its foot leaves no room.** With two buttons, on a small phone on its side with
  large text, the foot was cut off. `SheetPage` stands on `FillOrScroll` with a row's height as the floor of its body,
  so Submit stays in view elsewhere. The body keeps its own scroll inside, the one page with two scroll levels.

## Consequences

- She can enter the mikvah before she leaves, and the app says permitted from nightfall. If in the end she does not go,
  she has to delete the entry or change its night.
- Mikvahs that versions 0.1.0 to 0.1.3 saved a fraction of a millisecond before nightfall, which ADR 0091 left as they
  were, count now too.
- Two phones that share a calendar tell by the rules number that one of them has the older answers.
- `SnapshotTest`, `SeparationTest`, `AppModelTest` and `MikvahEntryScreenshotTest` hold this, and the fixture
  `57-mikvah-seconds-before-nightfall-counts`.
