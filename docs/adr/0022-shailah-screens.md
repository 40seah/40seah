# 0022. Shailah screens: the open-shailos list, the shailah card and the answer on the entry screen

- Status: Accepted; the round button no longer opens a shailah since [0034](0034-outside-review-engine-fixes.md): the chip does; amended by [0036](0036-one-tap-and-shared-controls.md), amended by [0069](0069-a-shailah-opens-on-the-entry-screen-like-every-entry.md) and [0070](0070-close-for-a-task-back-for-a-place.md), amended by [0091](0091-one-location-and-every-entry-confirmed.md), amended by [0129](0129-a-question-before-a-hefsek-is-kept-and-a-bedikah-not-clean-moves-it.md)
- Date: 2026-12-13

## Context

The engine has handled a shailah since M2 (pending, OK, Niddah, the preview of each answer, the flag for a mikvah
while one is pending), but the screens only had one answer sheet, opened from the round button for the latest
open shailah. The spec ("Shailah" and "Entry screen") asks for more: what the shailah is about, an answer that can
be recorded with the entry, an open-shailos chip and list on Today, a card per shailah that steps through the
list, the shailah on the day card, and Undo for every answer.

## Decision

- **What a shailah is about** (Stain, Bedikah, Other) and **a note on its answer** (which rav, what was said) are
  keys in the entry's payload, `kind` and `answer-note`, so the schema and the sync format stay as they are. They
  are labels for the user only: the engine treats every shailah alike. When an entry stops being a shailah, its
  answer, kind and answer note go with it.
- **Entry screen.** With Shailah picked, a second, smaller row of kind chips appears inside the Type block. The
  card under it is a list of rows: Day, Time, Location, then Answer (Ask rav, OK or Niddah; Ask rav saves it
  pending) and Note for every type. The helper line says what a known answer changes, from the engine's preview
  of the entry as if saved ("Counts as a sighting at 9:05 AM", then the new status). Shailah is left off the type
  row during the niddah days before a hefsek (when the button asks for a hefsek), where a question changes
  nothing, unless the entry already is one.
- **The open-shailos list** is every shailah with no answer, oldest first, read from the entries (not the engine's
  range). A small slate chip on Today ("2 Shailos"; a link line since ADR 0036) opens it; so does the round button
  when more than one is open. With one open, the button opens its card. A swipe toward the end of the line (right in English, left in Hebrew
  and Yiddish, as the layout mirrors) answers OK at once; a swipe toward the start opens a short sheet with what
  Niddah would change, and Confirm. Both come with Undo, and screen readers get both as actions on the row. The
  list closes by itself with its last open shailah.
- **The shailah card** shows the date, the time and the kind, OK · continue and Niddah with what each changes, and
  the note. Picking an answer starts the same countdown as an entry (the auto-save setting, scaled by the
  accessibility timeout); a tap elsewhere or typing pauses it, after which only Save saves; leaving the app while
  it runs saves at once. "Not yet" closes it. Opened from the list, arrows beside the date and a sideways swipe move
  to the previous or next open shailah. A shailah answered before opens with its answer and note, offers Ask rav
  to reopen it, and saves only with Save.
- **Day card.** A day with a shailah, open or answered, shows a pill ("Shailah · 9:05 AM · pending") in place of
  the status line, which opens its card; the entry list adds "Record answer" under it.
- **Undo for an answer** puts back the answer and note it replaced, so a shailah answered by mistake is open again.

## Consequences

- Other shailahs still open are left out of an answer's preview: they are not that answer's doing.
- A shailah with no answer stays open whatever its date; nothing closes it but an answer or deleting it.
