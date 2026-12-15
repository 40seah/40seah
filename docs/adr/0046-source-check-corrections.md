# 0046. Preset values corrected by the source check, and a date kavua's return after the 24 months

- Status: Accepted; amends [0044](0044-shulchan-aruch-and-sephardi-presets.md)
- Date: 2026-12-15

## Context

A second reader checked every row of the four preset docs (`docs/presets/`) against the page images in Otzar
HaChochma. Most findings were citations and wording. Some found that a preset's value was not what its sefarim say,
and the owner decided those on 15 December 2026.

## Decision

- R. Mordechai Eliyahu, mikvah night after Shabbos (`separation.mikvah-night-after-rest-day`): she prepares that
  night, calmly, as the root (DT p. קמד; DTH 15:יג with Q&A ז). The quotation on DT p. קמה that the preset followed
  is about a Motzaei Shabbos that is Yom Tov.
- R. Mordechai Eliyahu, a Tisha B'Av put off from Shabbos (`separation.tisha-bav-put-off`): mikvah night moves, as
  the root. The dispute on DT p. קעא is about the Friday night (its cross-reference, pp. רא to רב; DTH 17:כה). No
  source for asking a rav on the night of the fast itself was found in the sefarim of any of the four presets, so
  the setting may be removed later; it stays for now, with `ASK_RAV` for Custom.
- R. Mordechai Eliyahu, blood found on a bedikah (`vestos.bedikah-blood`): no vest (DT pp. כז to כח; DTH 2:43 to
  2:44). Only a posthumous DTH Q&A (6:7 Q&A ו) reckons a following flow from the bedikah.
- R. Ovadia Yosef, a stray flow beside a vest kavua (`vestos.beside-kavua`): its date and haflagah are kept, as the
  root (TH 1, 2:6 note and 2:8 note, on SA 189:14). THK 16:11 is a general statement and does not name a stray
  flow.
- Under `AfterBirth.KAVUA_WITHIN_24_MONTHS`, a vest kavua of a date from before the pregnancy is kept on its first
  date after the 24 months and stays kavua only if she sees then (DT p. פה). A miss there sets it aside at once,
  not after three; when that date falls in a flow and is not tested, later misses count as usual. A vest kavua of
  an interval was already kept only from the first period after them.
- The Chassidish onah beinonis bedikah (`BeinonisBedikah.ONCE_IN_DAY_ONAH`) keeps its value. The engine already
  counts any bedikah from the start of the day onah on, after sunset included, which fits BB 11:3 and 11 n. י; only
  its wording, "before sunset", was wrong, and now says at least once each day, best after sunset at its end.

## Consequences

- The R. Mordechai Eliyahu preset no longer overrides the mikvah night after Shabbos or the Tisha B'Av put off, and
  now overrides blood found on a bedikah; the R. Ovadia Yosef preset no longer overrides a stray flow. No Chassidish
  value changes.
- Not modelled, and left for later: three bedikah findings on a fixed date or interval setting a vest (BB 10:7; THK
  16:7; DT pp. כז to כח); BB 22:6's leniency for a vest kavua set in the 24 months after a birth; a moved mikvah
  night on Yom Tov night (BB 18 n. יב); a stain that runs into the flow; a vest kavua that always falls on mikvah
  night (TH 1, 2:17; THK 2:21); a five-bedikos option for onah beinonis.
