# 0120. A mikvah may be entered before its night, and the app asks which night

- Status: Accepted, amended by [0128](0128-the-app-asks-when-it-was.md), amended by [0129](0129-a-question-before-a-hefsek-is-kept-and-a-bedikah-not-clean-moves-it.md)
- Date: 2026-12-27
- Amends: [0029](0029-hefsek-and-mikvah-are-entries-of-a-day.md), and in part
  [0014](0014-screens-theme-and-languages.md) (when an entry counts down),
  [0027](0027-booklet-bedikah-and-shailah-rules.md) (an open shailah and the mikvah),
  [0064](0064-pages-scroll-where-the-room-is-short.md) (when the entry page's foot scrolls),
  [0067](0067-today-shows-notifications-again.md) (the mikvah reminder once it is entered),
  [0091](0091-one-location-and-every-entry-confirmed.md) (entries saved before are not repaired),
  [0093](0093-reminders-keep-coming-when-the-app-is-not-opened.md) (what comes before an offer on Today) and
  [0102](0102-her-calendar-on-his-phone-read-only.md) (her city, after a mikvah entered ahead)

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
  entry made now can be of, the nightfall it counts from while that is ahead, and the date a night is postponed to. The
  entry screen only shows them.
- **On the day of mikvah night, tonight.** The card says "Tonight" with the date, and "Counts from nightfall" with its
  time. No countdown runs, since the entry is of something still to come: she presses Submit. A postponed night is the
  same on the day it moved to.
- **On a later day with no mikvah entered, from dawn until nightfall, it asks.** The card has a button for last night
  and one for tonight in place of Submit, side by side where the page is wide enough, and one tap saves. Nothing is
  chosen for her, and no countdown runs. "Night of" opens the calendar for an earlier night.
- **From nightfall until dawn, as before,** with the countdown. "Night of" says "Tonight" with the date rather than
  "Today", and "Last night" where it is that.
- **Before the date of mikvah night a press is most likely a mis-tap.** In the seven days it keeps its time and does not
  count (ADR 0029). Once they are over and the night is postponed, a mikvah does count at once, as before; the card says
  so with the date it is postponed to, and only she saves it.
- **A mikvah entered ahead changes nothing until its nightfall.** The engine leaves it out of the facts of now
  (`EntriesNow`), so the calendar, her cautions, the bedikos and what comes next are as they would be without it. Today
  says it is entered and from when it counts, and its reminder does not come. The button opens it rather than make a
  second; another type picked there is a new entry, so a stain seen that afternoon does not replace the mikvah.
- **What is ahead has it already.** The days ahead on the calendar, the reminders of the onahs after it and the note
  before Shabbos are worked out with it from its nightfall on, since the phone may not work them out again until then.
  That note still says to prepare for it.
- **It counts from nightfall where she is that evening,** if she travels. An entry made before nightfall in the place it
  was made in is before the mikvah, and one made after it is after, wherever she is later, so no answer changes with
  where she is or once the night is over. The phone of one who sees her calendar goes by where she was when she saved
  it (ADR 0102), from then on and not from its nightfall.
- **An open shailah holds the mikvah.** While a shailah waits for its answer a mikvah does not make her permitted, whether
  she entered it ahead or at night: she stays apart until the answer (ADR 0027; Code of Jewish Family Purity, p. 24).
  Until now one entered at night ended the wait. The owner decided on 27 December 2026 that both are held: it is the
  cautious side, and one rule is clearer than two. The mikvah stays as entered, so with the answer OK she is permitted
  from it on, and the answer's card says of OK "As if you had not asked", which holds before the mikvah and after it.
  A shailah asked after the sighting and before the mikvah no longer waits once another sighting begins the days again.
  One asked while permitted waits for its answer through a sighting too.
  `Cycle.mikvahHeld` says whether a shailah holds a mikvah, for the day card, the entry card and the mikvah reminder.
  Until a mikvah is entered the days ahead are drawn as if it will be on time and the answer OK; after it, as waiting.
- **A sighting before nightfall sets it aside.** It is then no mikvah of any seven days, and nothing warns her of it,
  also when a new hefsek followed that day.
- **A mikvah up to ten seconds before nightfall is at nightfall** (`FixedRules.nightfallAllowance`). An entry made
  early is saved at nightfall exactly, and when the zmanim are worked out more precisely nightfall moves: by up to 1.7
  seconds in Brooklyn and 7.2 in Reykjavik when the libraries changed (ADR 0105). Such an entry must not stop counting.
  Ten seconds is the app's own choice, about its own arithmetic and not a halachic leniency: the app shows nightfall to
  the minute, and never saves a mikvah of a night before the nightfall it worked out. `Engine.RULES_NUMBER` goes up
  to 4.
- **The entry page stands on `PageFrame`.** In a short room (`Sizes.PinnedFootRoom`) its foot is pinned only while the
  countdown runs, so that is always in view; else it scrolls after the body, in the page's one scroll (ADR 0064). So a
  tap that stops the countdown gives a small screen to the entry, the one change of arrangement that is not on the room
  alone. The question of which night is scrolled into view as it opens.

## Consequences

- She can enter the mikvah before she leaves, and the app says permitted from nightfall. If in the end she does not go,
  she has to delete the entry or change its night.
- Mikvahs that versions 0.1.0 to 0.1.3 saved a fraction of a millisecond before nightfall, which ADR 0091 left as they
  were, count now too.
- A mikvah is saved at the nightfall of her settings then. If she later sets a later nightfall, that one is before it
  and no longer counts, as has been so of one entered at night; she enters it again.
- A shailah she never answered keeps her apart from the update on, also one of an earlier cycle, as one asked while
  permitted always has. The owner decided on 27 December 2026 that she must be able to find it: Today's line names the
  latest one by its date ("Shailah from Dec 6 waiting for an answer") and a tap opens it, and once after the update a
  card at the top of Today asks what the rav said, with OK, Niddah and Still waiting. It comes before an offer, and
  either answer asks first. The card is only for a shailah last saved before this phone first ran such a version
  (`PhoneValue.OLD_SHAILAHS`), while it is what keeps her apart, and never on a phone that shows another's calendar or
  that had no entries then. Still waiting ends the question on that phone; the line stays. A new phone that restores
  its backup before the app first opens may ask once more.
- Two phones that share a calendar tell by the rules number that one of them has the older answers.
- `MikvahEnteredAheadTest`, `OpenShailahTest`, `SnapshotTest`, `SeparationTest`, `AppModelTest`, `OldShailahTest` and
  `MikvahEntryScreenshotTest` hold this, and the fixtures `57-mikvah-seconds-before-nightfall-counts` and
  `58-open-shailah-holds-the-mikvah`.
