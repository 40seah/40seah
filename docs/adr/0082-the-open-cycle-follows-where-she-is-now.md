# 0082. The open cycle follows where she is now

- Status: Accepted; amended by [0084](0084-a-vest-onah-after-travel-east-asks-a-rav.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md),
  amended by [0147](0147-each-minhag-follows-its-own-sefer.md), amended by
  [0154](0154-an-onah-a-trip-made-shorter-goes-by-her-minhags-sefer.md), amended by
  [0163](0163-an-onah-after-a-trip-is-a-setting.md)
- Date: 2026-12-20
- Amends: [0011](0011-halachic-engine-and-defaults.md), [0041](0041-presets-as-layers-bneh-beisecha.md),
  [0074](0074-one-source-of-truth-for-every-calculation.md),
  [0075](0075-halachic-numbers-are-named-outside-the-calculator.md),
  [0083](0083-every-preset-in-one-table.md)

## Context

[0011](0011-halachic-engine-and-defaults.md) has projected onahs take their times from where she is now, and entries
from their own place; [0074](0074-one-source-of-truth-for-every-calculation.md) has the seven clean days and mikvah
night go by the place of the entry they follow, and the hefsek deadline by the sighting's. So after a flight her mikvah
night stayed at the old place's nightfall, and a mikvah recorded at the new place's nightfall was judged early. On 20
December 2026 the owner decided that times are always where she is, with "ask your rav" only after travel east, and then
only across time zones. Bneh Beisecha (Otzar 611015) treats only that case and leaves it to a rav: 18:10 with note כא
(printed pp. רכא to רכב) for mikvah night, whether she waits to make up the hours, where Kinyan Torah is strict and
Shevet HaLevi lenient; and siman 9, the paragraph after note יא (printed pp. צו to צז), for onahs, where Migdalos
Merkachim keeps both places' onah. It says nothing of travel west, of the hefsek's time or of recounting the days. R.
Mordechai Eliyahu counts each day by its own sunset and sunrise (DT p. פז, cited in docs/presets/mordechai-eliyahu.md),
which agrees with local times.

## Decision

- **A cycle's times go by where she was, or is.** `TimelineCalculator` works out the end of the seven days and mikvah
  night, with its moves, preparation and end:
  - at the mikvah's own place, for the mikvah that counted: the walk records it once it is after nightfall ending
    day 7 where it was recorded, and a second pass uses it. One before that nightfall where she immersed is early
    there, and skipped. So history does not move when she travels again;
  - where this phone is now for the cycle still open. Its hefsek deadline moves there too, from the sighting's place.
    The calculator finds that cycle in its first pass and, when an entry in it, or a closed cycle's mikvah, was
    recorded elsewhere, runs a second pass with `openFrom` and the mikvahs' places, as it does for blocked nights;
  - at the hefsek's place for a cycle a later period ended.

  An entry's own checks, such as a hefsek after candle lighting, stay where it was recorded.
- **Sooner here, on another clock, asks a rav.** When the place of the cycle's times keeps another UTC offset from the
  hefsek's place at nightfall ending day 7 there, and that nightfall comes before nightfall that day at the hefsek's
  place, the engine flags `SEVEN_DAYS_END_SOONER_HERE`, which Today shows as a caution: "ask your rav". On 20 December
  2026 the owner chose to leave out moves inside one time zone (New York to Boston), so the caution no longer turns on
  and off as she moves around town; the times still follow where she is for any move. A time zone is read as a UTC
  offset, so two zones on one clock count as one: Atlanta or Detroit to New York (up to an hour sooner) and Athens or
  Istanbul to Jerusalem (half an hour to an hour) ask nothing; and two zones that change their clocks on different
  days count as two for those days. Mostly this is travel east across a zone, but a move north in winter across one,
  or west across the date line, can show it too. It is skipped where either nightfall is a fallback, and a later
  hefsek drops the earlier one's flag.
- **Fixed for now, a setting later.** The strict views (waiting out the hours, keeping both places' onah) are not built
  in, and the policy is fixed in code with the notice, as the owner decided, though others hold otherwise; this amends
  the rule that only what nobody disputes is fixed (ADRs 0041, 0075, 0083), for a row marked so. It is to become a
  setting in the preset table (ADR 0083), whose default is this policy, with Kinyan Torah's and Migdalos Merkachim's
  views as options; meanwhile the table has it as a "Fixed in code" row, with its sources and who holds otherwise (ADR
  0083). A vest onah reached by travel east is marked in a later change. `TravelTest` holds the cases; the golden
  fixtures hold one place per history, so they cannot.

## Consequences

- Someone who is not travelling but whose phone is not where she recorded the hefsek, such as in another part of town,
  sees mikvah night move by seconds or minutes, with no caution.
- One day of Yom Tov or two (ADR 0031) now follows where she is for the open cycle's mikvah night and preparation, so a
  visitor to Eretz Yisrael gets one day.
- Each phone works out the open cycle where it is, so two phones sharing her entries in different places (ADR 0051) can
  show different mikvah nights. Spouse sync is to work it out where she is, not where his phone is.
- A mikvah recorded somewhere other than its hefsek is now judged by nightfall where she immersed, in closed cycles too.
- No existing fixture or test expectation changed. Strings: one caution in English, Hebrew and Yiddish.
