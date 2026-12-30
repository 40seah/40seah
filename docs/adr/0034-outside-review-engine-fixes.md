# 0034. Engine fixes from the outside reviews

- Status: Accepted; amended by [0169](0169-the-sephardi-minhagim-count-ninety-days-of-a-pregnancy.md)
- Date: 2026-12-14

## Context

Two outside reviews of the engine found entries it took in silence or counted wrongly. The answers below come from
the Code of Jewish Family Purity (page numbers are from it). Halacha counts months by the Hebrew calendar only.

## Decision

- **An early mikvah changes nothing.** A mikvah before nightfall after day 7, or one with no seven days at all, is
  flagged and ignored: tevilah is at night after the seven days (pp. 36 and 50). The seven days, their bedikos and
  reminders go on. One after day 7 but before a mikvah night moved for a fast or after Shabbos counts, and is
  flagged.
- **A forgotten mikvah.** A sighting 14 days or more after day 7 with no mikvah between is a new period, flagged as
  a possible missing entry, not a restart of the seven days.
- **A second hefsek.** A hefsek during or after the seven days, before a mikvah, starts them again from it, as when
  she counts anew (p. 33), and is flagged.
- **The engine's warnings show.** Today's second line names a flag of the period in progress since its latest
  hefsek (an early mikvah, a second hefsek, a late hefsek, an onah on mikvah night, an early hefsek, bein
  hashmashos, missing entries: the first of these found), and tells her to ask her rav where it needs one. A
  pending shailah, preparing for mikvah night and a missing bedikah come first, and it never hides the hefsek
  deadline or the time of mikvah night. None show once she is permitted.
- **A shailah no longer takes over the button.** While one waits, she is separated (p. 24), the second line says so,
  and the chip on Today opens it (its card when there is one, the list when there are several). The button stays on
  the next entry, so a sighting, hefsek or mikvah can still be saved. The mikvah reminder waits for the answer to a
  shailah of these seven days; the hefsek reminders go on.
- **A required bedikah comes first.** When a later onah's reminder and an earlier onah's required bedikah are both
  due, Today asks for the required one.
- **Hebrew months.** The 24 months after a birth and the three months of pregnancy are counted in Hebrew months
  (`plusHebrewMonths`), not civil ones (pp. 64 and 75).
- **Across the 24 months.** The interval from the last sighting during the 24 months to the first after them is a
  haflagah like any other (p. 75). No interval counts across a birth or miscarriage itself, even from a sighting in
  the pregnancy.
- **A flow after a sighting that does not count.** A flow that starts a niddah period after a stain or a sighting
  that does not set vestos sets its own (p. 66: the day bleeding begins counts).
- **Kavua of the date.** A period on another day between three on the same date does not stop a kavua of the date
  (pp. 71 and 82). A sirug is found even after an earlier date whose chain broke. A kavua of the weekday needs an
  interval of a whole number of weeks counting both days (29 days is four weeks), which fixes a count one day off.

## Consequences

- Entries saved before keep their times; only how they count changes. An early mikvah in an old history now leaves
  the seven days running until a later mikvah.
- No setting or Chassidish default changes.
- A kavua of the weekday she accepted from intervals of 28 days no longer matches what the engine finds, so it stops
  applying; she is offered the right one (29 days, four weeks) if her entries show it.
- Day cards and the calendar do not show the warnings yet.
