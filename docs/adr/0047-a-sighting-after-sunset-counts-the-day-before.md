# 0047. A sighting after sunset counts the day before for the five days (Chassidish)

- Status: Accepted, amended by [0074](0074-one-source-of-truth-for-every-calculation.md),
  [0105](0105-kosherjava-3-1-is-the-zmanim-reference.md) and
  [0162](0162-the-app-answers-for-each-minhag-and-leaves-no-rule-to-her-rav.md)
- Date: 2026-12-15

## Context

The app counted a sighting after sunset as the next day for the days before the hefsek, which BB 14:3 brings only
as "ויש מחמירין" (n. ו*: those who follow the Geonim as a stringency everywhere). BB's own ruling, "מפי גדולי
הוראה" (n. ו), counts it as the day before until Rabbeinu Tam's bein hashmashos, since by his reckoning it is still
day; in bein hashmashos itself "תעשה שאלת חכם" (n. ז). The owner read the notes on the page images (611015, pp. קעו
to קעז [196 to 197]) and decided on 15 December 2026 that the Chassidish preset follows BB here.

## Decision

- A new setting, `separation.sighting-after-sunset`: `EARLIER_DAY` (BB 14:3) or `LATER_DAY` (the app's rule
  before it). Chassidish is `EARLIER_DAY`; a sighting before Rabbeinu Tam's bein hashmashos is day 1 on the day of
  that sunset. In his bein hashmashos, until nightfall, the next day counts and the sighting is flagged to ask a rav.
- With `LATER_DAY`, the whole time from sunset to nightfall is flagged, as before.
- Rabbeinu Tam's bein hashmashos begins 3¼ of the 4 mil from sunset to nightfall. At the app's 72-minute
  nightfall that is 58.5 minutes after sea-level sunset, KosherJava's `bainHashmashosRT58Point5Minutes`, which the
  zmanim comparison checks in fifty cities. It is worked out from the sunset the app already has, since the
  library's `ComplexZmanimCalendar` costs about 1000 times more to build. For a nightfall set in other minutes or in
  degrees the app scales it the same way, its own choice: the library's other forms (13.24 degrees, two stars,
  13.5 minutes before 7.083 degrees) each go with one nightfall of their own.
- Only a sighting counts the day before, and not one in the seven days or before the mikvah, which has no five
  days (BB 14:4). A stain, a birth or a miscarriage after sunset counts the day after, as before.
- Where the sun does not reach sunset or nightfall and the app guesses the time, a sighting after that guessed sunset
  counts the day after and is flagged: a leniency does not rest on a guess.
- It changes only the five days. For vestos a sighting after sunset stays a night onset (BB 9:2).
- The Shulchan Aruch root, and with it R. Ovadia Yosef and R. Mordechai Eliyahu, keep `LATER_DAY` until their
  sefarim are read for this in Otzar by the owner.

## Consequences

- A Chassidish woman who sees in the hour after sunset, before Rabbeinu Tam's bein hashmashos, waits one day less.
  `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease` was changed on purpose.
- Day 1 of the niddah days is kept on the cycle (`Cycle.firstDay`), so the count on Today and the ring agree with it.
- Custom keeps only what differs from its base, so a Custom user on the Chassidish base gets `EARLIER_DAY` too.
- The old rule counted a moment after sunrise but still in the previous evening's bein hashmashos, which only polar
  days reach, as two days on; it now counts it as that day, under both values.
