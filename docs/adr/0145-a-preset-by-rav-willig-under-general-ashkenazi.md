# 0145. A preset by R. Mordechai Willig, under General Ashkenazi

- Status: Accepted, amended by [0150](0150-the-rulings-that-needed-a-calculation-of-their-own.md)
- Date: 2026-12-28
- Amends: [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) (General Ashkenazi has a child),
  [0026](0026-bedikah-check-offs-and-mikvah-night-moves.md) (a bedikah may be asked for the next morning),
  [0028](0028-chassidish-preset.md) (whether a vest kavua set aside comes back is a setting) and
  [0031](0031-booklet-rules-fixed-in-code.md) (three of its fixed rules become settings: whether an early period is a
  change, whether one return brings a vest kavua back, and whether other vestos ask for a bedikah)

## Context

A user asked for the minhag of Yeshiva University. R. Mordechai Willig, of its roshei yeshiva, has a siman on vestos in
his עם מרדכי on the Shulchan Aruch (Otzar HaChochma 675816, siman 24; two rulings are from siman 23), read on the page
images. It rules on the main questions of vestos and leaves many others. A second source, Halachipedia's reports of his
shiurim, was read but not heard; the table of rulings marks it "(website)", and one cell rests on it alone. The owner
decided on 28 December 2026 to add a preset by them, as far as the app can record his rulings: where he rules what no
setting could say, the setting is added, and every rule he does not speak of follows General Ashkenazi. Where he first
writes tentatively and then concludes, the owner decided the same day to go by the conclusion (p. קל).

## Decision

- **A child of General Ashkenazi.** `PresetId.MORDECHAI_WILLIG` (`mordechai-willig`) is the first child in the Ashkenazi
  group, listed after Chabad. It bears his name and not the university's, whose poskim do not all rule as he does.
- **Its own cells are the rules he speaks of,** each with its source, in the table of rulings, where what is inferred is
  marked. A few more say that a rule of the root is moot in it. Thirteen differ from the root:

  | Setting | Value | His words |
  |---|---|---|
  | `vestos.onah-beinonis-days` | `DAY_30` | p. קכג |
  | `vestos.onah-beinonis-length` | `SIGHTING_ONAH`, inferred | p. קכג |
  | `vestos.onah-before-beinonis` | `NEVER` | p. קכ |
  | `vestos.beinonis-bedikah-days` | `DAY_30_BEST_ON_31`, new | p. קכג |
  | `vestos.long-cycles` | `AFTER_THREE_PAST_30_OR_BY_29`, new; how it is held partly inferred | pp. קכד and קכט to קל |
  | `vestos.reminder-bedikah-until` | `NOT_ASKED`, new | pp. קכב to קכג |
  | `vestos.or-zarua-vestos` | `NONE` | p. קכ |
  | `vestos.longer-interval` | `UPROOTED` | pp. קכז to קכח |
  | `vestos.yom-hachodesh-carried` | `NOT_KEPT` | p. קכח |
  | `vestos.outside-her-cycles` | `NOT_KEPT`, new; how it is held partly inferred | pp. קכח to קל |
  | `vestos.kavua-after-changes` | `GONE`, new | pp. קכו to קכט |
  | `vestos.beside-kavua` | `STRAY_KEPT`, inferred | p. קכט |
  | `vestos.bedikah-blood` | `NO_VEST` | p. קטו |

- **Two rules are new,** open to Custom too. Every other preset has the value the app worked by before:
  - `vestos.outside-her-cycles`: whether a yom hachodesh is kept when it falls sooner or later after her last period
    began than any cycle she has had, once she has had three. Blood that set a vest of its own counts among them. A
    haflagah is always kept, being an interval she had: from the last bleeding, as in every preset. One period in that
    time is enough for such a date to be kept again: he writes "אם לא ראתה אף פעם אחת" (p. קכח).
  - `vestos.kavua-after-changes`: whether a vest kavua is gone for good after three periods in a row not on it, sooner
    ones too, or an interval or a date comes back with one period on it. The three need no bedikah: "כל ששינתה ג"פ נעקר
    וסת קבוע" (p. קכט), and the Ramban he follows asks for one only of a woman who stopped seeing (p. קכו). Of a
    sirug, the periods between its dates, as many as there were when it was set, are no changes. One that only passed,
    with no period at all, comes back either way.
- **Three rules have a new option:**
  - `BeinonisBedikahDays.DAY_30_BEST_ON_31`: she stays separated after day 30's onah until a bedikah, and one made at
    any time since that onah began is enough, but Today says it is best on day 31 (`StatusLine.BedikahBestOn`) and the
    reminder comes at her morning bedikah time (`VesesOnah.bedikahBest`), which the Notifications page then shows, or at
    sunrise if that time is after candle lighting. If that day is Shabbos or Yom Tov, it comes as the onah ends, or once
    the Shabbos or Yom Tov is over if that is within it too. If another vest on that onah asks for a bedikah, it is
    asked for as the onah ends. While one from an earlier onah is still due, Today shows that one.
  - `ReminderBedikahUntil.NOT_ASKED`: a haflagah or a yom hachodesh asks for no bedikah. The reminder of day 31, which is
    onah beinonis, stays where a preset has one.
  - `LongCycles.AFTER_THREE_PAST_30_OR_BY_29`: onah beinonis is not kept by one whose periods three times came by day 29
    either, until three in a row come later.
- **Her own cycles are held as a vest kavua** in both rules, by his "גם בוסת שלילי לימים יש דין וסת קבוע" (p. קל). What
  follows from that, or from his other words, is marked **(inferred)** in the table:
  - A cycle goes from where one period began to where the next did. Bleeding again before the seven clean days are over
    counts neither for her cycles nor against them, and in a period that is not on a vest kavua it is no second change.
    After them it is a new period, though mikvah night was put off or no mikvah is entered. He says that a vest goes by
    the beginning of the full period and not by stains (p. קטו).
  - A pause ends nothing, as it does not end a vest kavua. As for one, only cycles with no pause between them set it, and
    changes on both sides of one join to end it (the table brings the sources, which are not his). For a vest kavua of an
    interval, the first period after one is neither on it nor off it.
  - While vestos are stopped, as in a pregnancy or the months after a birth, nothing is set and what was set waits: such
    a sighting is a chance one (p. קכא). Afterwards it holds again, as a vest kavua does (SA 189:34).

`MordechaiWilligPresetTest`, `PresetTableTest`, `KavuaTest`, `OnahRulesTest` and golden fixtures 97 to 104 and 106 hold
these.

## Consequences

- The new rules and options change no other preset's answer: every earlier golden fixture has the result it had.
  A later change to General Ashkenazi reaches this preset wherever it has no cell of its own.
- One fault of every preset is fixed with it: an onah she went to the mikvah in calls for no bedikah after it (ADR 0074),
  but once a bedikah was entered, the calendar held her apart from that onah until it (golden fixture 105).
- `Engine.RULES_NUMBER` is 10, for the two rules each preset now has and for that fault.
- An older version of the app that is sent a calendar under this preset asks to be updated.
- Three of his rulings need something new for her to enter, and are not built: separating while stains come before the
  flow and a sighting without a הרגשה, which sets no vest that is not kavua (both p. קטו), and a vest haguf (pp. קכט to
  קל).
