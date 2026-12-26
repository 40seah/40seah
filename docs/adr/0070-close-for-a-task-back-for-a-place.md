# 0070. Close for a task, Back for a place

- Status: Accepted; amended by [0091](0091-one-location-and-every-entry-confirmed.md) and
  [0100](0100-setup-asks-the-minhag-and-shows-how-far-along-it-is.md)
- Date: 2026-12-19
- Amends: [0022](0022-shailah-screens.md), [0026](0026-bedikah-check-offs-and-mikvah-night-moves.md),
  [0065](0065-navigation-on-navigation-3-one-back-stack-in-appmodel.md),
  [0069](0069-a-shailah-opens-on-the-entry-screen-like-every-entry.md)

## Context

Three screens worked unlike the rest of the app. Answering Niddah on the open-shailos list asked in a sheet of its
own, with its own Cancel and Confirm, while every other step that asks first uses one dialog. On the Past periods card
the periods already saved were plain rows that did nothing, while a saved entry everywhere else opens its Edit entry
page. And the open-shailos list and the week of bedikos had the entry screen's header, Close on a disc over a small
centered title, while the Settings pages, which are also places one goes into, have Back and a large title. The owner
asked on 19 December 2026 for all three to match the rest of the app.

## Decision

- **Close for a task, Back for a place.** A page that is a task to finish or cancel, the entry screen, has Close on a
  disc and a small title (`SheetPage`, now the entry screen's alone). A page one goes into to look or pick, a setting
  card, the open-shailos list or the week of bedikos, has Back and a large title (`CardPage`). The phone's Back closes
  either, as before (ADR 0065).
- **One way to ask first.** Niddah swiped on the open-shailos list asks in `askFirst`, as resetting Custom or
  replacing the times does, with the lines `answerEffect` gives: when the sighting counts, and how the status would
  read. `askFirst` takes lines of text for this, each its own paragraph, a marked term in its plain words, as its
  explanation would open under the dialog. The list's own sheet is gone; its Confirm is in the text color, as every
  confirmation's is.
- **A saved past period opens its entry.** Each period saved before, on the Past periods card, is a row that opens
  its sighting on the entry screen (`AppModel.openEntry`), as the day card's entries do. `AppModel.sightings` gives the
  card the stored sightings, one a day, in place of their bare dates. As a page now opens over the card, the periods
  added but not saved yet and the answer about the mikvah are kept with `rememberSaveable` (`pastPeriodsSaver`), so
  they are still there on Back.
- **Undo on every page gone into.** Every `CardPage` shows what `LocalPageFoot` gives at the foot of its body, above
  its bottom row and clear of the system bars, and `App` gives it the Undo bar. So a setting card, the open-shailos
  list and the week of bedikos all offer Undo while it lasts, whichever page made the save (`JustSaved`), as Today
  does, and deleting a saved period from its entry offers Undo on the card.

## Consequences

The list and the week look and work like the Settings pages, and Niddah asks like every other confirmation. The empty
list says so in a `Note` at the top, as other cards do, in place of a large line a third of the way down. Every
`askFirst` dialog now shows each of its lines as its own paragraph, the Minhag times one too. A period saved by
mistake from the Past periods card can be changed or deleted there. `ShailahScreenshotTest` checks the list and the
week have Back and no Close, and that Niddah asks with what it would change;
`SettingsModelJvmTest.aSavedPeriodOnThePastPeriodsCardOpensItsEntryAndDeletingItOffersUndoThere` and
`SavedPagesTest.periodsNotYetSavedAreStillOnThePastPeriodsCardAfterASavedOnesEntryCloses` check the card. The
requirements spec (a document outside the repository) should say the same where it describes these screens.
