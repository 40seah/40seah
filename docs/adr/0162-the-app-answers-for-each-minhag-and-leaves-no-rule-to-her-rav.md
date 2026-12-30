# 0162. The app answers for each minhag, and leaves no rule to her rav

- Status: Accepted, amended by [0163](0163-an-onah-after-a-trip-is-a-setting.md),
  amended by [0164](0164-days-with-no-bedikah-and-one-after-sunset-by-each-sefer.md)
- Date: 2026-12-29
- Amends: [0147](0147-each-minhag-follows-its-own-sefer.md) (that a rule may be left to her rav, and the values below),
  [0087](0087-her-ravs-answers-are-saved-beside-the-preset.md) (when the page of her rav's answers is there, and what it
  lists), [0086](0086-the-stricter-side-until-her-rav-answers.md) (the stricter side is not the way of any preset until
  he answers), [0044](0044-shulchan-aruch-and-sephardi-presets.md) and
  [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) (values of theirs),
  [0047](0047-a-sighting-after-sunset-counts-the-day-before.md) (the question on a sighting in bein hashmashos)
  and [0150](0150-the-rulings-that-needed-a-calculation-of-their-own.md) (the questions on long cycles, on a missed
  bedikah and on Yom Tov for a visitor)

## Context

Only for 40seah. After ADR 0147 a few rules were still left to her rav, where her minhag's sefer sends her to one or
has no ruling. The app then went by a stricter side and said "ask your rav". On 29 December 2026 the owner went through
what was left and decided each: the app gives an answer, and asks nothing. In a rare case she asks by herself, and the
app does not step in. Each ruling, with its page, is in its cell of `docs/presets/presets.md`, read on the page images.

## Decision

- **No rule of a preset is left to her rav.** "Left to her rav" stands only in the two rows on travel, until ADR 0154 is
  built (`RavLine`). `PresetTableTest.onlyATripLeavesAnythingToHerRavInAnyPreset` holds it.
- **The values that change:**

  | Rule | Minhag | Now | Source |
  |---|---|---|---|
  | `separation.missed-bedikah-day` | Chassidish | Day 7 with no bedikah adds a day only with one recorded on a day between; with none, seven new days (`ADD_A_DAY_IF_CHECKED_BETWEEN`) | BB 16, Shaar Habayis s.k. ד*, p. קצח; NG Niddah 56:8 to 56:9, p. תעה |
  | `separation.vest-onah-on-mikvah-night` | General Sephardi, and with it R. Mordechai Eliyahu | Mikvah night stays. On a vest kavua they stay apart that night (`KAVUA_APART_OTHERS_STAY`) | THK 2:20, p. לו; TH 1, 2:15 |
  | `vestos.kavua-past-a-short-month` | General Ashkenazi, and with it R. Willig | A vest kavua in full (`FULL`) | Chayei Halevi 189 n. כה, p. קנ |

- **The lenient side goes on the general preset,** where its children agree or have no ruling, and a child has a cell
  only where its own posek is stricter. So R. Ovadia Yosef and R. Mordechai Eliyahu have no cell of their own for a vest
  on mikvah night, nor for a sighting after sunset.
- **For General Ashkenazi, where R. Shmuel Wosner has no ruling,** R. Yochanan Wosner of Montreal is next (Chayei
  Halevi).
- **What stays as it was, and only stops asking:**
  - A sighting after sunset: the next day by Chassidish only in Rabbeinu Tam's bein hashmashos (`EARLIER_DAY`), and from
    sunset by the Sephardi presets (`LATER_DAY`). The note on Today says only that it counts as a night sighting.
  - A hefsek entered after sunset counts for the next day, in every preset, but for the 13.5 seasonal minutes of R. Ovadia
    Yosef (ADR 0150). The app says that and no more: she may have pressed the button later than she made it, and can set
    the time. Where a line about mikvah night stands, such as to stay apart that night, Today shows that one instead.
  - A Chassidish mikvah night on the night of day 30, after a period that began by day, is postponed as after one by
    night (Berachas Yehudah 5:20, p. צז).
  - For R. Ovadia Yosef onah beinonis is kept again after a birth, also by one whose long cycles had set it aside.
  - R. Mordechai Eliyahu's mikvah night stays where day 7 was missed within five days of a bedikah, if she checks that
    night or the next day. When that day is over with none recorded, and no mikvah entered, she is asked about day 7, as
    in every preset, and if she missed it the seven days start again
    (`MissedBedikahDay.RECOUNT_UNLESS_CHECKED_WITHIN_5_DAYS`). Of a bedikah of day 7 not in its time she is only told.
  - Yom Tov that is kept in one of the two places only, for a visitor: each preset's own value.
- **An answer her rav gave stays in force.** Each `RavQuestion` keeps its name, as it is the stored key of an answer.
  Settings has the row "Questions for your rav" only while there is an answer (`AppModel.offers`). Its page lists what he
  is to be asked each time and has come up, then his answers. Each can be taken back, and with the last one the page
  closes. It takes no new answer but to a question he is asked each time (`HalachicSettings.askedEachTime`).
- **Where the seven days would start again and a bedikah of another day could change that,** the question about the missed
  day says so, and to enter it first; so does the line on a bedikah of day 7 that was not in its time
  (`MissingBedikah.byOtherDays`).
- **Custom has every rule now,** as none is held back for her rav, but one that an answer of his still sets.
- **Where asking is the ruling, the app still says so:** the `ASK_RAV` options of Custom, a period or stain that is
  recorded as a shailah, and what ADR 0147 lists beside them, but a sighting in bein hashmashos and a missed bedikah.

`RavAnswersTest`, `SeparationTest`, `SephardiPresetsTest`, `OnahRulesTest`, `RavQuestionsPageTest` and the golden
fixtures 25, 41, 107, 118, 131 and 143 to 145 test it.

## Consequences

- Some days come out differently for whoever has one of the presets in the table, also from entries already saved, so
  `Engine.RULES_NUMBER` goes up to 14, and a couple who share have to update both phones. The release's
  notes have to say so.
- Whether a Chassidish woman counts seven new days hangs on what she recorded: a bedikah she made on a day between and
  did not record is as none, as it has been for General Ashkenazi.
- A cycle that is over is worked out again too. Where she answered that she missed day 7, recorded no bedikah between, and
  went to the mikvah after the one added day, that mikvah is now before its time, and the app says so.
- A question with no answer saved has no page to answer it on. Whose rav rules otherwise sets it in Custom.
