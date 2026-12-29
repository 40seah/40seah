# 0152. The app sets every vest kavua by itself

- Status: Accepted
- Date: 2026-12-29
- Amends: [0017](0017-onah-settings-and-kavua-suggestions.md) (patterns she accepts or ignores, and a switch for onah
  beinonis on each vest kavua), [0031](0031-booklet-rules-fixed-in-code.md) (how a vest kavua is set as a setting,
  patterns always suggested, and no way to turn one off), [0076](0076-the-next-30th-is-searched-until-found.md) (how far
  a date that steps is searched for), [0085](0085-the-chabad-preset.md) (Chabad's `AUTOMATIC_SIMPLE`),
  [0086](0086-the-stricter-side-until-her-rav-answers.md) (from when a pattern that steps, a date of every second month
  and a weekday vest are kept), [0102](0102-her-calendar-on-his-phone-read-only.md) (vest kavua decisions in what is
  shared), [0116](0116-the-calculator-is-a-class-for-each-step.md) (what `KavuaFinder` keeps) and
  [0147](0147-each-minhag-follows-its-own-sefer.md) (that patterns are hers to accept)

## Context

Only for 40seah. The app set a vest kavua of a fixed interval or date by itself, and offered any other pattern on a page
of its own in Settings, where she accepted or ignored it. Until she did, nothing was kept for it. That asked her to
decide a halacha that her minhag's sefer already decides, and a page not opened left out onahs she has to keep.

The owner decided on 29 December 2026: she is not asked any question, a vest kavua is treated like any other halacha in
the app, and the page, the questions and all behind them go.

## Decision

- **Every pattern is set by itself,** when her minhag's sefer sets it. Where the sefer first keeps it only lechumra, the
  app does: its onahs are kept beside all her other vestos, and one period more on it makes it a vest kavua in full.

  | Pattern | Only lechumra | In full | Source |
  |---|---|---|---|
  | A date that steps, such as 15 Nissan, 16 Iyar, 17 Sivan | From 3 periods | From 4 | SA 189:7 with Taz 8 and Shach 18 to 19; BB 29:1; SSH 189:7; TK 24:84 and 24:87; DT p. עה |
  | An interval that steps, such as 30, 31 and 32 days | From 4 | From 5 | BB 29:1 n. ד; SSH 189:5:1; TK 24:86 to 87; DT pp. עו to עז |
  | One date every second month | Chabad: from 3 | Chabad: from 4; the others: from 3 | TK 24:77; SA 189:9 and 189:12 with Shach 22 to 26; BB 29:6; SSH 189:12:1; DT p. עח |
  | A weekday | As it was: `vestos.weekday-vest` | | ADR 0147 |

- **The date of every second month is a setting,** `vestos.sirug-vest`, as minhagim differ on it. On the 30th, past a
  month with no 30th, it goes by `vestos.kavua-past-a-short-month`, as a date of every month does.
- **A date that steps past the end of the month is a setting too,** `vestos.step-past-the-month`: it goes on into the
  next month, only lechumra from there on (BB 29:5; SSH 189:7:3), or it ends there (TK 24:91).
- **Custom can leave it out,** by `vestos.vest-kavua`: with `KAVUA_NOT_KEPT` the app sets no vest kavua, by periods or
  by blood found on bedikos. Each period keeps its own vestos and onah beinonis, and rules that set one of those aside
  for another reason, such as `vestos.long-cycles`, go on. The owner decided it on 29 December 2026, for Custom alone:
  no sefer read for this holds so, and every preset keeps a vest kavua, as the rule's name says. The other rules under
  "Vest kavua" stay on Custom's list, do nothing then, and count again once it is on.
- **The rest is fixed in code,** as no preset differs and no choice was asked for. All of it is in
  `docs/presets/presets.md`, with who holds what.
- **A period on a vest kavua she had is not the first of a pattern that steps, of a weekday or of every second month,**
  not even lechumra (Shach 189:18, 24 and 26; SSH 189:7; TK 24:77, 24:81 and 24:89). Of an interval that steps it is the
  first interval that does not count. A fixed interval or date is set whatever came before it, as none of these sefarim
  says otherwise: so golden fixture 96, whose vest set within the months after a birth stands beside the one from
  before.
- **What gives way.** A date of every second month gives way to the same date in every month (TK 24:80), and a date that
  steps to a fixed interval that its periods came by (TK 24:94). For Chabad, a date of every second month kept only
  lechumra also gives way to such an interval. What gave way while only lechumra is kept again beside the interval once
  a period comes on it alone (TK 24:78 to 79 and 24:94), as a weekday vest is.
- **An interval that steps goes on stepping when its onah passed with no period on it** (TK 24:92 to 93, and Chayei
  Halevi 189 n. 47): once 24 days passed, 25 is next, whenever she saw. One that gets shorter is over when no day is
  left of it, which is inferred: she has no onah of it to keep.
- **Gone:** the Vest kavua page and its words in the search of Settings; Accept, Ignore, "Stop keeping it" and the onah
  beinonis switch; the line on Today that sent her there; the rule `vestos.kavua-activation`; and Chabad's question for
  a rav on patterns that step, which Taharah Kehalachah rules on. Whether onah beinonis is kept beside a vest kavua is
  for `vestos.beside-kavua` alone.
- **What stays:** what a vest kavua is, among the terms; the reason on each onah of one, which says when it is kept only
  lechumra; and "Counts toward a vest kavua" on an entry, for what her rav told her.
- **What was saved before is not read,** with no migration, as in ADR 0031: her answers in `kavua.<pattern>` and the
  Custom rule stay among the settings, are still sent to a phone she shares with, and do nothing. `PRIVACY.md` says so.

`KavuaFinder` and `KavuaPatterns` hold it. `KavuaTest`, `StepPastTheMonthTest`, `NextThirtiethTest`,
`SettingsRepositoryTest` and the golden fixtures 06 and 135 to 142 test it.

## Consequences

- A pattern she ignored or stopped is kept again if her entries make one, and onah beinonis ends beside a vest kavua
  where she had turned that switch off. The release's notes say so.
- Some onahs come out differently, so `Engine.RULES_NUMBER` goes up to 13, and a couple who share have to update both
  phones.
- Three dates that step by the same number of days are common where cycles are close to regular. Each such pattern adds
  onahs until three of them pass, with a bedikah where her minhag asks for one, or a fourth period sets it. Where no
  bedikah is recorded on them they do not end, as in the sefarim (BB 10:9; SSH 189:4:3; TK 24:87). An onah kept only
  lechumra counts for all that an onah does, so it can also move mikvah night. An interval that gets shorter goes on
  doing so meanwhile, and can come to that night.
- Whoever was told by her rav not to keep a pattern marks one of its periods as not counting toward a vest kavua.
