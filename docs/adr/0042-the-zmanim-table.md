# 0042. The zmanim table, and its link with the minhag

- Status: Accepted, amended by [0086](0086-the-stricter-side-until-her-rav-answers.md),
  [0122](0122-the-chabad-presets-own-times.md), [0126](0126-every-zman-and-its-strict-minute.md),
  [0135](0135-whose-shitos-he-goes-by.md) and
  [0161](0161-the-minhagim-open-by-group-and-a-switch-says-what-it-changes.md)
- Date: 2026-12-14

## Context

The owner asked for a Zmanim settings page, opened from a gear on the Zmanim page, where every time the app works
out is chosen. Nightfall and candle lighting were Custom rules on the Minhag page, so a time lived in two places,
and the Zmanim page could not show more times than the calendar needs. A minhag brings its own times, so the page
and the minhag must agree, and the page must stay in the shared modules (ADR 0039) with no niddah word in it. The
design and its open questions are in the Zmanim shitos settings page document.

## Decision

- **Each time is stored once, in the zmanim table**, rows under the prefix `zman.` (`ZmanimTable`):
  - `zman.nightfall` ("minutes:72" or "degrees:8.5") and `zman.candle-lighting` ("18") are the calendar's times
    (`CalendarTime`). They are shared rows, so they back up and reach the other phone (ADR 0051).
  - `zman.<luach time>` holds the keys of the shitos that are on, such as `["16.1-degrees", "72-minutes"]`, and
    stays on the phone. The luach times (`LuachZman`) are shown on the Zmanim page; the calendar never counts by
    them. This release has dawn (16.1° and 72 minutes) and midday.
  - A missing row, or one this version cannot read, is the starting value, so only what she changed is stored.
    Starting values are pinned by `ZmanimTableTest`: 72 minutes, 18 minutes, dawn at 16.1° and midday.
- **The zmanim table owns the times; a minhag writes to it.** Choosing a named minhag sets its times, in the same
  transaction as the preset. A named minhag always counts by its own times, whatever rows another phone left, so it
  means the same everywhere; only Custom reads the table. Changing a calendar time under a named minhag asks first;
  then the minhag becomes Custom, starting from it, with only that time changed. Choosing a named minhag whose
  times differ from hers lists the times it replaces and asks first; her own times do not come back with Custom
  afterwards, and the pop-up says so. Resetting Custom, or starting it from another base, resets the times too, and
  asks first whenever she has changed anything. The luach list never touches the minhag.
- **Custom stores only the rules she edited** (`SettingsCodec.rows`). A rule like its base's has no row, so a
  correction to the base reaches her. Every rule is now a choice; the number and twilight rule kinds are gone.
- **The shared page only shows.** `ZmanimSettingsPage` and `ZmanimCard` in `:zmanim-ui` take the times and lists
  and hand each change to the app that hosts them. 40seah adds its notes (what the calendar counts from each time)
  and the pop-ups, which name the minhag.
- **The All times choice is remembered** on the phone (`Flag.ZMANIM_ALL`), and shows the luach times that are on,
  by the clock; a time the sun does not reach that day comes last.

## Consequences

- A tester who changed nightfall or candle lighting under Custom goes back to the Chassidish values: the old rows
  (`time.nightfall`, `time.candle-lighting-minutes`) are no longer read. No version was released with them.
- A new luach time or shita is one `LuachZman` entry and its strings; the KosherJava comparison checks every shita.
- Later: the other luach times with their Yiddish and Hebrew names, and which are on to start.
