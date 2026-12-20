# 0035. Display fixes from the outside reviews

- Status: Accepted, amended by [0066](0066-common-parlance-for-halachic-terms.md)
- Date: 2026-12-14

## Context

The outside reviews ([0034](0034-outside-review-engine-fixes.md) has the engine part) also found screens that
disagreed with the engine or with each other, and data that could break the app.

## Decision

- **Hebrew days on Today.** The seven days' count changes at sunset like the Hebrew day. From the hefsek until day 1
  begins at sunset Today says "The seven days begin at sunset", and from sunset after day 7 until nightfall the ring
  stays full. After that, while a moved mikvah night is still to come, it says "Before mikvah". "Hefsek today · By …" ends at sunset; then the next hefsek day shows. The date line names the weekday of
  the Hebrew day, so after sunset on Friday it says Shabbos with Shabbos's date.
- **Times stay.** A line that takes the place of a detail line (a pending shailah, preparing for mikvah night, a
  missing bedikah, a caution) takes the first line instead when the detail is today's hefsek deadline or the time of
  nightfall on mikvah night. The day card keeps the line that says where things stand.
- **Days ahead.** A day card ahead shows the next steps on time, as the calendar draws them: a hefsek before its next
  deadline while one is due, then the mikvah half an hour into mikvah night. The calendar and the card share this one
  projection, which replaces the calendar's own drawing of an open "before mikvah".
- **Intervals.** The day card's intervals are the engine's (`Timeline.vestStarts`): both days counted (p. 65), from
  every period that sets vestos, a sighting in the seven days included and a birth not, and none across a pause. Its
  day count runs from the latest period of any kind.
- **Data from a newer version.** A restore or import with an entry type, time zone, preset or rule value this version
  cannot read is refused whole, as "made by a newer version", instead of being saved and breaking every later read.
  An export's version byte is read unsigned.
- **A failed backup restore** is caught, logged by its kind only (the message could quote the records), and its file
  removed. Android restores only into the same or a newer app, so this means a damaged file.
- **Location.** A newer fix cancels the lookup of an older one, so an older place never lands last. The city list
  is kept once loaded, even when the lookup that loaded it was cancelled.

## Consequences

- No halachic rule or setting changes.
- A day card ahead can show a status that depends on entries not yet made; past days and today show only what was
  entered.
