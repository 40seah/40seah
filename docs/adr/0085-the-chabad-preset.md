# 0085. The Chabad preset, a root of its own

- Status: Accepted
- Date: 2026-12-20
- Amends: [0041](0041-presets-as-layers-bneh-beisecha.md), [0044](0044-shulchan-aruch-and-sephardi-presets.md) and
  [0048](0048-two-presets-offered-for-now.md)

## Context

[0041](0041-presets-as-layers-bneh-beisecha.md) planned Chabad as a child of a Shulchan Aruch root, added once its
values were confirmed, and [0048](0048-two-presets-offered-for-now.md) offered only Chassidish and Sephardi (R. Ovadia
Yosef). Since [0083](0083-every-preset-in-one-table.md) a new preset is a `PresetId`, its name's strings and a column
of `docs/presets/presets.md`. On 20 December 2026 the owner asked for a Chabad preset. The Chabad sefarim were read
from the page images in Otzar HaChochma: the handbook Kitzur Dinei Taharah (Kehot, Kollel Menachem under R. Y. A.
Heller, at the Rebbe's instruction; 181658), R. Y. Farkash's Taharah Kehalachah (26965, 26966), R. Y. Y. Hendel's guide
(85199) and the Shulchan Aruch Harav, hilchos niddah (27194). Dvar Tohar (R. T. Kasimov) and R. D. Tabardovitch's
sefer are not in the library. The values below are this change's reading of those sefarim, proposed for the rav;
neither the owner nor the rav has ruled on any of them yet.

## Decision

- **A root of its own.** `PresetId.CHABAD` (`chabad`) is a root, after Chassidish, and offered: the Minhag card and
  Custom's "Start from" list it. Like R. Ovadia Yosef's, it is offered before a rav confirms it, under the notice every
  preset shows until then (`Presets.REVIEWED_BY_RAV`), setting aside 0041's wait for the rav. On 20 December 2026 the
  owner chose to show it now, on the Minhag card and in Custom's "Start from", under the same notice as the other
  presets, while its values await the rav's review (rulings-log questions 32 to 46). Its name is "Chabad", חב״ד in
  Hebrew and Yiddish (`preset_chabad`). It differs from both roots on too many rules to be a child of either: from
  Chassidish on day 31, the Or Zarua onah, the haflagah, the missing 30th and blood on a bedikah; from Shulchan Aruch on
  the length of onah beinonis, the hefsek's day, the longer interval and more. Whether to build it on another root is
  the rav's question.
- **Its rulings are a column of the table**, with their sources, in `docs/presets/presets.md`; `docs/presets/chabad.md`
  is written from it. What sets Chabad apart: onah beinonis on day 30 only, its whole night and day (SAH 189 s.k. 1;
  KDT 8:7); no Or Zarua onah (Hendel p. 173; TK 24:29); the haflagah counted in onahs from the night after the hefsek
  (`ONAHS_FROM_END_OF_FLOW`; KDT 8:9; TK 24:46 to 47); no yom hachodesh after a sighting on a 30th when the next month
  has none (`SKIP`; TK 24:35, from the Tzemach Tzedek; Hendel p. 174); blood on a bedikah counted as a sighting
  (`AS_A_SIGHTING`; KDT 8:17); in an onah, hugging and kissing a stringency (KDT 9:2; SAH 184 s.k. 6).
- **Where the sefarim are silent or disagree, the cautious option**, marked in its cell **(cautious default, for the
  rav)**, and one value read off what they say, **(inferred, for the rav)**: a date that fell during a later flow is
  carried (KDT 8:13 against TK 24:40); a sighting after sunset counts as the later day for the hefsek; light talk in
  an onah is forbidden with its option; onah beinonis in early pregnancy is day 30 only (TK 24:96; the Mivtza guide).
  A value whose source leaves a question open is marked **(for the rav)**. The preset's introduction lists every
  question for the rav.
- **How a vest kavua is set** follows the Kitzur, `AUTOMATIC_SIMPLE`: a date by three times, a haflagah by four
  sightings, by themselves (KDT 8:4, 8:8, 8:9), and a rav for the rarer kinds (8:16). The Mivtza Taharas Hamishpacha
  guide's "consult your Rav" whenever a pattern comes three times, which `CONFIRM_ALL` would follow, is on the rav's
  list.
- **Times.** The preset keeps the app's nightfall (72 minutes) and candle lighting, as every preset does; Chabad
  calendars use 6° and 8.5° (chabad.org, not checked in print). Times per preset are not built.
- **Checked by** `PresetTableTest`, `PresetDocsTest`, `SettingsTest.chabadIsOffered`, `RuleTextTest` and the golden
  fixtures `28-chabad-day-30-onahs-from-the-hefsek.json` and `29-chabad-carried-date-and-the-later-day.json`.

## Consequences

- A phone can choose Chabad, and Custom can start from it. No other preset's value changes here; the Chassidish values
  still match `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease` (ADR 0086 then moves some). The other
  presets' cells now cite Taharah Kehalachah 24:10 for keeping both onahs only where she does not know whether she saw
  before or after sunset, as read on the image, instead of 24:9 to 10 from the OCR.
- The Sources cards under Help show Chabad's rulings only where a rule's value has its own text, as for the Sephardi
  presets ([0044](0044-shulchan-aruch-and-sephardi-presets.md)). What an onah forbids, which Help, Sources lists under
  every preset, now has its own text for each of its options: `AFFECTION_A_STRINGENCY`, Chassidish's and Chabad's,
  cites Kitzur Dinei Taharah 9:2 too and names the Or Zarua onah only where one is kept, and `AFFECTION_FORBIDDEN`,
  which until now showed Chassidish's text, says hugging and kissing are forbidden. An option's own text is found by
  its strings (`namedOrNull`), so `Source` no longer lists those options by hand.
- Not built: Hendel's rule that a flow more than 7 days after blood on a bedikah keeps both times; a second bedikah
  after nightfall on day 30 (TK 24:17); TK 24:109's immersion on the vest's onah after all when the next night is
  Friday night or the move would put it off further; asking a rav to uproot a vest kavua (KDT 8:11), where the app
  uproots it by itself after three misses; a second washing on the night after Shabbat beside the eve's
  (KDT 5:12), which the preparation reminder does not name; and Chabad's nightfall. Every value awaits the rav's
  review.
