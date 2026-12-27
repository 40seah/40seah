# 0069. A shailah opens on the entry screen, like every entry

- Status: Accepted; amended by [0070](0070-close-for-a-task-back-for-a-place.md), amended by [0091](0091-one-location-and-every-entry-confirmed.md),
  amended by [0114](0114-the-model-is-one-part-for-each-job.md)
- Date: 2026-12-19
- Amends: [0022](0022-shailah-screens.md)

## Context

A shailah had two screens. Made from the round button, or tapped under the day card's entries, it opened on the entry
screen, where its day, time, place, kind, answer and note can be changed and it can be deleted. From Today's
open-shailos line, the day card's pill or a row of the open-shailos list it opened the shailah card instead, laid out
apart, which could only pick OK or Niddah and add a note on the answer. The owner found on 19 December 2026 that a
shailah entered by mistake could be neither changed nor deleted from there, and that the day card's pill, which took
the status line's place, did not match the rest of the app, and asked for one look for every entry.

## Decision

- **One screen.** A saved shailah opens on the entry screen wherever it is tapped: a row of the open-shailos list, the
  day card and a bedikah tick held by a shailah (`AppModel.openEntry`). It behaves as any saved entry there: no
  countdown, Save, and a quiet Delete with Undo. Its Answer row and the helper line under the card say what the answer
  changes, as before.
- **The shailah card goes.** `ShailahCard`, `AnswerDraft`, `AnswerActions`, `Page.Answer` and the arrows between open
  shailos are removed, and with them the countdown on an answer. `DraftCountdown` holds only the entry screen's draft,
  and `CountdownArea` is the entry screen's foot.
- **One note.** A shailah has the entry's note. A note on the answer saved before joins it, on its own line, when the
  shailah is opened, and moves into it when saved. The `answer-note` key stays readable; only a swipe on the list
  still keeps one, as Undo puts it back.
- **Day card.** The status line stays under the date on every day. A shailah is a row under Entries like every entry,
  with its time, and its state under its name ("Waiting for the rav’s answer", "OK" or "Niddah").
- **The list is always one place.** Today's open-shailos line opens the list however many are open, also with one,
  which before opened that shailah directly (`AppModel.openShailahList`); the owner chose this the same day, as the
  list was hard to find. Its swipes to answer OK at once or Niddah after a confirmation, and their Undo, stay. Deleting
  or answering its last open shailah closes it.
- **Today's date line.** The open-shailos line sits beside the date or under it, and the bell stays at the end of the
  first line (`LineWithEnd`, shared with `RowFrame`); before, the bell wrapped under the date with the line. The owner
  noticed it the same day.

## Consequences

Every entry, a shailah included, is changed and deleted the same way. Answering a shailah is now Answer, then Save,
with no Undo bar, as for any edit; the answer can be changed again at any time. Stepping from one open shailah to the
next is done from the list. The requirements spec (a document outside the repository) has its "Shailah" section
updated to match. `AppModelTest.aPendingShailahOpensOnTheEntryScreenToAnswerChangeOrDelete`,
`aNoteOnTheAnswerSavedBeforeJoinsTheShailahsNote` and `ShailahScreenshotTest` cover it.
