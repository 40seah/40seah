# 0101. A tour plays the app itself, once on every phone

- Status: Accepted, amended by [0102](0102-her-calendar-on-his-phone-read-only.md)
  and [0166](0166-the-zmanim-app-has-a-tour-on-the-frame-of-40seahs.md)
- Date: 2026-12-25
- Amends: [0096](0096-help-shows-how-to-use-the-app.md),
  [0100](0100-setup-asks-the-minhag-and-shows-how-far-along-it-is.md)

## Context

Help had a Tour row that said the tour was coming soon (ADR 0096). The owner decided on 25 December 2026 that the tour
shows the useful parts of a mikvah calendar, such as opening a day, seeing its onah and asking why, and that it plays
the app's real screens instead of drawings of them, so it stays right when the app changes. He also decided that it runs
once on every phone, those that already have the app included, while setup stays for new phones.

## Decision

- **The app plays itself.** `Tour` has four pages (`TourPage`): Today through the seven days, recording a hefsek, the
  next onah and its Why, and a term's meaning. Each draws `AppPages`, the same pages as the app, in a `Showcase`: a
  frame that takes no touch and whose finger runs each piece's own action. No screen, text or rule is written a second
  time.
- **A made-up calendar in memory.** `TourCalendar` is the app's own model over a database that only exists while its
  page is open (`Platform.memoryDriver`), by the rules of her minhag alone (`minhagRules`), at a clock the tour moves.
  It begins with one sighting, and every date that matters after it, and mikvah night's nightfall, is one the engine
  names, so it holds for every minhag, rules mixed by chance and nightfalls from sunset to three hours after
  (`TourCalendarTest`). Nothing of hers is read but her minhag, and nothing is written
  (`theTourTouchesNothingOfHers`).
- **Once on every phone.** The tour is a `SetupStep` with the next number. A new phone ends setup on a page that
  offers it, with Not now. A phone set up before opens on it after What's new and any new question. Done, Skip, Not
  now, or Back on its first page, is the end of it. If the app is closed in the middle, or on the page that offers it,
  the tour opens the next time, as on a phone set up before, but no question she answered comes back. A phone that
  cannot keep a database in memory has no tour.
- **Steps that ask nothing.** Welcome, the offer and the tour have no part in setup's bar, and Back on them does not
  go to the step before (`SetupStep.asks`).
- **She sets the pace.** Each page plays for six to ten seconds and rests on its last picture, with one button to
  pause it or play it again. When the phone asks for less motion, each page opens on its last picture. A screen reader
  hears the page's title and sentence and none of the picture.
- **Help keeps it.** The Tour row opens the same tour. The pictures on How to's pages now show what the engine says of
  made-up entries (`madeUpToday`, `madeUpWeeks`), not colors typed in for each day.

## Consequences

A change to a screen changes the tour with it. The finger finds a piece by what a screen reader calls it, so a renamed
button is still found, but a page whose steps change needs its `TourPage` changed; `TourTest` plays every page to its
end. The Hebrew and Yiddish texts need a native speaker's check.
