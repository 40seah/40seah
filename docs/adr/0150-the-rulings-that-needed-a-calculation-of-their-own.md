# 0150. The rulings that needed a calculation of their own

- Status: Accepted, amended by [0162](0162-the-app-answers-for-each-minhag-and-leaves-no-rule-to-her-rav.md),
  amended by [0164](0164-days-with-no-bedikah-and-one-after-sunset-by-each-sefer.md)
- Date: 2026-12-29
- Amends: [0147](0147-each-minhag-follows-its-own-sefer.md) (what it left for later, but an onah in which she flies; and
  that after a miscarriage the app says to ask a rav about a vest kavua),
  [0011](0011-halachic-engine-and-defaults.md) (that every vest waits for the period after a miscarriage),
  [0026](0026-bedikah-check-offs-and-mikvah-night-moves.md) (one more place a bedikah is kept under),
  [0045](0045-a-vest-kavua-is-kept-and-tested-in-its-own-onah.md) (that a vest kavua is of one onah),
  [0105](0105-kosherjava-3-1-is-the-zmanim-reference.md) (how the months after a birth on a 30th are counted),
  [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) (General Ashkenazi's 24 months after a birth),
  [0044](0044-shulchan-aruch-and-sephardi-presets.md) and [0085](0085-the-chabad-preset.md) (values of theirs),
  [0086](0086-the-stricter-side-until-her-rav-answers.md) (three of its notices are rules now),
  [0087](0087-her-ravs-answers-are-saved-beside-the-preset.md) (what a noted answer means once its question has a rule)
  and [0145](0145-a-preset-by-rav-willig-under-general-ashkenazi.md) (how long its long cycles hold)

## Context

Only for 40seah. ADR 0147 set each minhag by its own sefer wherever the app had an option for the ruling. Some
had none: the app could not work them out, so it kept a stricter side or sent her to a rav where her sefer answers. The
owner approved on 28 December 2026 to follow the sefer in these too, also where it is the more lenient
side. Each ruling, with its page, is in its cell of `docs/presets/presets.md`, read on the page images.

## Decision

- **New rules.** Each is a setting, with a cell for every minhag, and can be changed on Custom:

  | Rule | Minhag | Value | Source |
  |---|---|---|---|
  | `vestos.months-after-a-birth` | General Ashkenazi | Two full years, a leap month added (`LEAP_MONTH_ADDED`) | SSH pp. 38 to 39 |
  | | The others | 24 Hebrew months, a leap month one of them | NG Niddah 109:6 |
  | `vestos.after-a-miscarriage` | Chassidish, Chabad | A vest kavua of a date or a weekday at once; after day 40 of the pregnancy, like a birth | NG Niddah 112:5; TK 24:101 |
  | | The others | A vest kavua of a date or a weekday at once | SSH p. 38; Heichalei Deah pp. 60 to 61 |
  | `vestos.equal-onahs` | General Ashkenazi | Three equal numbers of onahs, by day and by night in turn, kept lechumra (`LECHUMRA`) | SSH 189:13 n. א, p. קיט |
  | | The others | No vest kavua | |
  | `vestos.rosh-chodesh` | General Ashkenazi, the three Sephardi | The 30th in one month and the 1st in another set a vest kavua of Rosh Chodesh | SSH 189:6:4; Minchas Shaul 11:6; DTH 7:39 |
  | | Chassidish | The same, only after the 1st, the 30th and the 1st | NG Niddah 94:4 |
  | | Chabad | No vest kavua | |
  | `vestos.long-cycles-after-a-pause` | R. Mordechai Eliyahu, R. Willig | Onah beinonis stays set aside after a pregnancy and a birth | DTH 7:95, Q&A לד; Am Mordechai 24, p. 130 |
  | | The others | It is kept again, as it was | |
  | `separation.hefsek-after-sunset` | R. Ovadia Yosef | After the fact, one up to 13.5 seasonal minutes after sunset counts for the day before | TH 2, p. רפז |
  | | The others | The day that begins then, as it was | |
  | `separation.yom-tov-for-a-visitor` | R. Ovadia Yosef | From Eretz Yisrael, she prepares abroad on the second night itself, at home and in private | YT 200 n. כז |
  | | The others | As it is kept where she is, as it was | |

- **New options of rules there were:**

  | Rule | Minhag | Now | Source |
  |---|---|---|---|
  | `separation.vest-onah-on-mikvah-night` | Chabad | Mikvah night moves one night only; where that is Friday night or would move it again, it stays and they stay apart (`MOVES_ONE_NIGHT`) | TK 24:109 |
  | `vestos.findings-set-a-vest` | R. Mordechai Eliyahu | Three findings on a bedikah ask only for a bedikah on that day (`BEDIKAH_THAT_DAY`) | DT p. כח |
  | `separation.missed-bedikah-day` | R. Mordechai Eliyahu | A forgotten day 7 changes nothing where a bedikah was at most five days before that night: she checks before the mikvah (`RECOUNT_UNLESS_CHECKED_WITHIN_5_DAYS`) | DTH 14, Q&A א |

- **For Chabad, in the calculation alone.** A weekday vest that gave way to its interval is kept again beside it once a
  period comes on the weekday alone (TK 24:79). Three equal intervals set a vest kavua by their number of onahs, also
  where the first period was in the other onah (SAH 189 s.k. 36; TK 24:47): the calculator had asked for one onah
  throughout, which holds only where an interval is counted in days.
- **A pregnancy's days** count from the mikvah of her last period, that night as day 1, not from one after a stain. With
  no mikvah entered no day is known, and a miscarriage is not like a birth. One within the 24 months after a birth
  leaves those months as they are (NG Niddah 112:6).
- **Both days of Rosh Chodesh** are kept where a month has two, for R. Mordechai Eliyahu too, and only a month in which
  both passed is a miss. KosherKotlin names Rosh Chodesh but leaves out 1 Tishrei, so `MonthDates.nextRoshChodesh` goes
  by the 30th and the 1st.
- **Two full years** after a birth on the 30th end on the 30th where that month has one; every other count of months from
  a 30th stays as ADR 0105 has it.
- **An onah that asks only for a bedikah** is in `Timeline.checks`, apart from the onahs she keeps, so nothing separates
  her on it. Under the word Permitted, and in the note before Shabbos, it says after a clean bedikah. The calendar has no
  mark for it on a day ahead, as it marks when a couple is apart; its day card has it. On an onah she keeps for another
  vest the bedikah is asked for after it, and holds her apart until it is done, like that of any vest kavua.
- **A vest kavua equal in onahs** is kept by day and by night in turn, from the onah of her last period.
- **The bedikah that makes up for day 7** is checked off on Today as one before the mikvah, with the time it is done, and
  its entry keeps that as its slot, `"before-mikvah"`.
- **A vest kavua kept while other vestos are paused** shows on Today and in the reminders, where the line "Vestos paused"
  used to stand alone.
- **The hefsek's day** is one function, `HalachicClock.hefsekDate`. The 13.5 minutes are KosherKotlin's own
  (`tzais13Point5MinutesZmanis`), the same shita the zmanim app lists. A hefsek within them counts for the day before only
  where that day is not too early for one; otherwise it is of the day that begins.
- **Her rav's answers stay over the new rulings.** Three questions had only a notice: the leap month, long cycles after a
  pause, and Yom Tov on a visit. Where he noted that the app's way stands, or is to be asked each time, the way the app
  had then stays (`Rule.whileAsked`). The three have a rule now, so they are named by it, and the visitor's is on the
  questions page wherever a minhag leaves it to her rav. With that no minhag has an empty page, and the text for one is
  gone.

`OnahRulesTest`, `KavuaTest`, `SeparationTest`, `TravelTest`, `SephardiPresetsTest`, `RavAnswersTest` and the golden
fixtures 119 to 134 hold these.

## Consequences

- Some past days, onahs and mikvah nights come out differently, so `Engine.RULES_NUMBER` goes up to 12, and a couple who
  share have to update both phones.
- On Custom the new rules follow the base she chose. One who had set R. Willig's long cycles over another base finds
  them ending at a pregnancy, until she sets `vestos.long-cycles-after-a-pause` too.
- A date or a weekday kept after a miscarriage is new for every minhag: before, all vestos waited for her next period.
- No minhag has been reviewed by a rav, and the app goes on saying so.
- The zmanim app stays as it was.
- Later: an onah in which she flies.
