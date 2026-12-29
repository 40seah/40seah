# 0026. Bedikah check-offs, the bedikah after an onah, and mikvah night on Shabbos, Yom Tov and fasts

- Status: Accepted; the neutral pending shailah is superseded by [0027](0027-booklet-bedikah-and-shailah-rules.md), and
  the preset is Chassidish since [0028](0028-chassidish-preset.md); slots 3 and 4 and a clock time for each bedikah are
  superseded by [0030](0030-two-bedikos-a-day-at-most.md); the mikvah-night-on-a-fast flag and the shailah minimum-days
  setting are fixed in code since [0031](0031-booklet-rules-fixed-in-code.md); the week sheet is a page with Back since
  [0070](0070-close-for-a-task-back-for-a-place.md); the check-offs switch is superseded by
  [0088](0088-the-bedikos-she-keeps-are-her-ravs-instruction.md); amended by
  [0145](0145-a-preset-by-rav-willig-under-general-ashkenazi.md), where the reminder may come the next morning, and
  [0150](0150-the-rulings-that-needed-a-calculation-of-their-own.md)
- Date: 2026-12-13

## Context

Several designs for bedikos, shailos and stains were made at different times, and the spec held some that contradicted
each other. The owner went through them on 13 December 2026 and settled each one. This record holds the decisions
that change the engine, the stored data or a Standard Ashkenazi default.

## Decision

- **A bedikah entry names its place in the day.** The payload key `slot` holds `"1"` to `"4"` (the day's bedikos,
  as many as `bedikosPerDay`) or `"after-onah"`. With two a day, 1 and 2 are named Morning and Afternoon; otherwise
  "Bedikah N". Entries made before this have no slot and still count as bedikos; they just fill no tick. No schema
  change: the payload already holds a shailah's extras.
- **Check-offs.** During the seven days, Today shows one tick per bedikah of the day (a switch in Settings, on by
  default, hides them), and a week sheet fills in a missed one, or asks about one with a Shailah chip on each day. The tick of a bedikah with a
  pending shailah shows a question mark. A bedikah reminder has a Done button that checks it off without opening the
  app, on the private version of the notification only.
- **The last bedikah of the day goes before sunset** (the afternoon one, with two a day): its reminder comes by a lead
  that defaults to 30 minutes and is set in Settings › Notifications; the others keep their clock times. With one a
  day there is no lead.
- **A shailah about a bedikah that the rav answers OK counts as that bedikah,** in the engine (it ends the wait after
  an onah) and on its tick.
- **The bedikah after an onah is required by default** (`bedikahOnOnah = REQUIRED`, a change to a Standard Ashkenazi
  default; it was a reminder only). She stays separated after an onah of onah beinonis or a vest kavua until a bedikah
  is recorded, unless a period begins first, or the onah fell while she was separated anyway. Today says "Bedikah
  needed after the onah", the calendar's onah tint runs on until the bedikah, and a reminder comes as the onah ends.
  An onah before the range asked for stays in the timeline while its bedikah is awaited, so every month of the
  calendar agrees.
- **Mikvah night on Yom Kippur or Tisha B'Av moves to the next night by default** (`mikvahNightOnFast = NEXT_NIGHT`,
  a change to a Standard Ashkenazi default; it was a flag). Flagging it instead is still a setting.
- **Mikvah night on Shabbos or Yom Tov stays where it is,** and the `MIKVAH_NIGHT_YOM_TOV` flag is gone. Instead the
  cycle carries a preparation day, the last weekday before the rest days (erev Shabbos or erev Yom Tov itself). Today
  and the day card say to prepare that day, and the notification an hour before candle lighting names mikvah night.
- **A shailah asked while permitted is neutral.** Today's ring and status word turn gray ("Shailah pending") rather
  than separated or permitted, with no line repeating it under the word (the day card, which has no word, keeps the
  line), and the calendar hatches from the question up to now until it is answered. If the answer is niddah, the
  wait before the hefsek is its own setting, `minimumDaysAfterShailah`, defaulting to the usual minimum (5).
- **Picking Mikvah while a shailah is open warns** on the entry screen, since the answer could change mikvah night.

## Consequences

- The Standard Ashkenazi defaults change in this release; `SettingsTest.theStandardDefaultsAreUnchangedByThisRelease`
  holds the new values.
- Bedikos made before slots existed fill no tick on Today or the week sheet, though the engine counts them as before.
