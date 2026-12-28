# 0145. A preset by R. Mordechai Willig, under General Ashkenazi

- Status: Accepted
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
  marked. A few more say that a rule of the root is moot in it. Twelve differ from the root:

  | Setting | Value | His words |
  |---|---|---|
  | `vestos.onah-beinonis-days` | `DAY_30` | p. קכג |
  | `vestos.onah-beinonis-length` | `SIGHTING_ONAH`, inferred | p. קכג |
  | `vestos.onah-before-beinonis` | `NEVER` | p. קכ |
  | `vestos.beinonis-bedikah-days` | `DAY_30_BEST_ON_31`, new | p. קכג |
  | `vestos.long-cycles` | `AFTER_THREE_PAST_30_OR_BY_29`, new; its end inferred | pp. קכד and קכט to קל |
  | `vestos.reminder-bedikah-until` | `NOT_ASKED`, new | pp. קכב to קכג |
  | `vestos.or-zarua-vestos` | `NONE` | p. קכ |
  | `vestos.longer-interval` | `UPROOTED` | pp. קכז to קכח |
  | `vestos.yom-hachodesh-carried` | `NOT_KEPT` | p. קכח |
  | `vestos.outside-her-cycles` | `NOT_KEPT`, new; its beginning and end partly inferred | pp. קכח to קל |
  | `vestos.kavua-after-changes` | `GONE`, new | pp. קכו to קכח |
  | `vestos.bedikah-blood` | `NO_VEST` | p. קטו |

- **Two rules are new,** open to Custom too. Every other preset has the value the app worked by before:
  - `vestos.outside-her-cycles`: whether a yom hachodesh is kept when it falls sooner or later after her last period than
    any interval she has had, once she has had three cycles in a row with no pause. A cycle goes from where one period
    began to where the next did, so bleeding again after a hefsek is none, and starts the three again **(inferred, the
    stricter side)**. Every interval she has had counts, also to blood that set a vest of its own. A haflagah is never
    outside them, being an interval she had.
  - `vestos.kavua-after-changes`: whether a vest kavua of an interval or a date, the two he speaks of, is gone for good
    after three periods in a row not on it, sooner ones too, or comes back with one period on it. A period with more than
    one flow, or with several unclean bedikos, counts once. A pass with no bedikah, where one is needed, is no change,
    and starts the count again. So does a period on its day by the count from where the period before began, though that
    one bled again since. One that only passed, with no period at all, comes back either way.
- **Three rules have a new option:**
  - `BeinonisBedikahDays.DAY_30_BEST_ON_31`: she stays separated after day 30's onah until a bedikah, and one made at
    any time since that onah began is enough, but Today says it is best on day 31 (`StatusLine.BedikahBestOn`) and the
    reminder comes at her morning bedikah time (`VesesOnah.bedikahBest`). If that day is Shabbos or Yom Tov, it comes as
    the onah ends, or once the Shabbos or Yom Tov is over if that is within it too. If another vest on that onah asks for
    a bedikah, it is asked for as the onah ends. While one from an earlier onah is still due, Today shows that one.
  - `ReminderBedikahUntil.NOT_ASKED`: a haflagah or a yom hachodesh asks for no bedikah. The reminder of day 31, which is
    onah beinonis, stays where a preset has one.
  - `LongCycles.AFTER_THREE_PAST_30_OR_BY_29`: onah beinonis is not kept by one whose periods three times came by day 29
    either, until three in a row come later, as a vest set by three is ended by three. Bleeding again after a hefsek is
    none of the three here too.

`MordechaiWilligPresetTest`, `PresetTableTest`, `KavuaTest`, `OnahRulesTest` and golden fixtures 97 to 104 hold these.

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
