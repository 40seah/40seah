# 0145. A preset by R. Mordechai Willig, under General Ashkenazi

- Status: Accepted
- Date: 2026-12-28
- Amends: [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) (General Ashkenazi has a child)

## Context

A user asked for the minhag of Yeshiva University. R. Mordechai Willig, of its roshei yeshiva, has a siman on vestos in
his עם מרדכי on the Shulchan Aruch (Otzar HaChochma 675816), read on the page images. It rules on the main questions of
vestos and leaves many others. The owner decided on 28 December 2026 to add a preset by it, in full: where he rules what
no setting could say, the setting is added, and every rule he does not speak of follows General Ashkenazi.

## Decision

- **A child of General Ashkenazi.** `PresetId.MORDECHAI_WILLIG` (`mordechai-willig`) is the first child in the Ashkenazi
  group, listed after Chabad. It bears his name and not the university's, whose poskim do not all rule as he does.
- **Its own cells are the rules he speaks of,** each with its page, in the table of rulings. Twelve differ from the root:

  | Setting | Value | His words |
  |---|---|---|
  | `vestos.onah-beinonis-days` | `DAY_30` | p. קכג |
  | `vestos.onah-beinonis-length` | `SIGHTING_ONAH`, inferred | p. קכג |
  | `vestos.onah-before-beinonis` | `NEVER` | p. קכ |
  | `vestos.beinonis-bedikah-days` | `DAY_30_BEST_ON_31`, new | p. קכג |
  | `vestos.long-cycles` | `AFTER_THREE_PAST_30` | pp. קכד and קכט |
  | `vestos.reminder-bedikah-until` | `NOT_ASKED`, new | pp. קכב to קכג |
  | `vestos.or-zarua-vestos` | `NONE` | p. קכ |
  | `vestos.longer-interval` | `UPROOTED` | pp. קכז to קכח |
  | `vestos.yom-hachodesh-carried` | `NOT_KEPT` | p. קכח |
  | `vestos.before-earliest-day` | `NOT_KEPT`, new | pp. קכח to קכט |
  | `vestos.kavua-after-changes` | `GONE`, new | pp. קכו to קכח |
  | `vestos.bedikah-blood` | `NO_VEST` | p. קטו |

- **Two rules are new,** open to Custom too. Every other preset has the value the app worked by before:
  - `vestos.before-earliest-day`: whether a yom hachodesh is kept when it falls sooner after her last period than any
    interval she has had, once she has had three in a row with no pause. A haflagah cannot, being an interval she had.
  - `vestos.kavua-after-changes`: whether a vest kavua is gone for good after three periods in a row on other days,
    sooner ones too, or comes back with one period on it. A pass with no bedikah, where one is needed, is no change, and
    starts the count again. One that only passed, with no period at all, comes back either way.
- **Three rules have a new option:**
  - `BeinonisBedikahDays.DAY_30_BEST_ON_31`: she stays separated after day 30's onah until a bedikah, and one made at
    any time since that onah began is enough, but Today says it is best on day 31 (`StatusLine.BedikahBestOn`) and the
    reminder comes that morning (`VesesOnah.bedikahBest`). If another vest on that onah asks for a bedikah, it is asked
    for as the onah ends.
  - `ReminderBedikahUntil.NOT_ASKED`: a haflagah or a yom hachodesh asks for no bedikah. The reminder of day 31, which is
    onah beinonis, stays where a preset has one.
  - `LongCycles.AFTER_THREE_PAST_30_OR_BY_29`: onah beinonis is not kept by one whose periods three times came by day 29
    either, until three in a row come later, as a vest set by three is ended by three. He says it tentatively
    ("ולכאורה", p. קכט), so the preset has `AFTER_THREE_PAST_30`.

`MordechaiWilligPresetTest`, `PresetTableTest`, `KavuaTest`, `OnahRulesTest` and golden fixtures 97 to 104 hold these.

## Consequences

- No other preset answers differently: every earlier golden fixture has the result it had. `Engine.RULES_NUMBER` is 10,
  since each preset has two more rules. A later change to General Ashkenazi reaches this preset wherever it has no cell
  of its own.
- An older version of the app that is sent a calendar under this preset asks to be updated.
- Two of his rulings need something new for her to enter, and are not built: separating while stains come before the
  flow (p. קטו), and a vest haguf (pp. קכט to קל).
