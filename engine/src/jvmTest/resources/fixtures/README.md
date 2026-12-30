# Golden fixtures

Each `.json` file here is one history: the entries in, the results expected out. `GoldenFixtureTest` runs them
all. Cycle patterns with results a rav has signed off on are the engine's acceptance tests: write a history in
plain words and it becomes a file here.

This repository is public. Never commit anyone's real history as it happened: keep the pattern (the weekdays,
the intervals, the times of day) but move it to other dates, put it in a generic place such as a city centre, and
leave out names and notes. Mark each file "Synthetic" in `notes`.

```json
{
  "name": "Short description",
  "notes": "Anything a reader should know, such as who checked the expected results.",
  "place": { "lat": 40.6501, "lng": -73.9496, "tz": "America/New_York", "label": "Brooklyn, NY" },
  "settings": { "preset": "custom", "vestos.weekday-vest": "four-periods" },
  "range": ["2027-01-01", "2027-03-31"],
  "entries": [
    { "type": "sighting", "at": "2027-01-03T10:00" },
    { "type": "shailah", "at": "2027-01-10T08:00", "outcome": "niddah" }
  ],
  "expect": {
    "cycles": [{ "earliestHefsek": "2027-01-07", "day1": "2027-01-08", "day7": "2027-01-14", "restart": false }],
    "onahs": { "night of 2027-01-31": ["beinonis30", "or-zarua"], "day of 2027-02-01": ["beinonis30", "hachodesh"] },
    "onahsComplete": true,
    "flags": ["bein-hashmashos-sighting"],
    "pendingShailahs": ["5"],
    "separatedBy": { "2027-01-12T12:00": "seven_days", "2027-01-20T12:00": null }
  }
}
```

- Each file has a line in `../rules-number.txt`; `RulesNumberTest` fails with the line to write (engine/AGENTS.md).
- `settings` is optional; without it the Chassidish preset applies. `"preset"` names any preset
  (`general-ashkenazi`, `chabad`, `mordechai-willig`, `shulchan-aruch`, `ovadia-yosef`, `mordechai-eliyahu`). Keys are
  those of `SettingsCodec`, and any value other than the preset's needs `"preset": "custom"`.
- Entry times are local clock times at `place`. Types: `sighting`, `hefsek`, `mikvah`, `bedikah`,
  `missed_bedikah` (a day of the seven she says she did not check on), `pregnancy`, `birth`, `miscarriage`,
  `stopped_nursing`, `shailah` (with `outcome` `pending`, `continue` or `niddah`, and `"aboutBedikah": true` for a
  shailah about a bedikah or `"aboutSpotting": true` for one about a spot). An entry's `id` defaults to its position, counting from 1.
- An entry can carry `"countsForVestos": false` (a sighting a rav said sets no vestos) or `"countsForKavua": false`.
- `movedTo` is optional: where she is now, when it is not `place`, with the local time `at` `place` when the app found
  her there: `{ "place": { ... }, "at": "2027-01-20T03:00" }`. The entries were made at `place`.
- `range` is the civil dates (inclusive) whose results are checked.
- Every key under `expect` is optional. `cycles` lists every cycle overlapping the range, with only the fields given
  checked. `onahs` names onahs as `night of <date the night begins>` or `day of <date>`; reason codes are
  `beinonis30`, `beinonis31`, `haflagah<days>` (`haflagah<onahs>-onahs` when counted in onahs), `hachodesh`,
  `hachodesh-moved`, `kavua-haflagah<days>`, `kavua-hachodesh<day of month>`, `kavua-<kind>` for the other kinds
  (`weekday`, `sirug`, `equal-onahs`, `rosh-chodesh`, `dilug-haflagah`, `dilug-hachodesh`), `hachodesh-carried`,
  `or-zarua` (one per vest it precedes) and `bedikah-onah` (an onah kept before a vest because bedikos found blood
  then). With `onahsComplete`, no other onah may appear in the range. `checks` lists, in the same way, every onah in the
  range that asks only for a bedikah. `flags` lists every flag in the range, in time order. `questions` lists the
  questions for her rav raised, by `RavQuestion` name, each once. `kavuahs` lists every vest kavua that was set, oldest
  first, as `kind:value:step:onah:<id of the first sighting that set it>`, such as `haflagah:28:0:day:1`, with `:onahs`
  when counted in onahs and `:lechumra` for one kept only lechumra. `mikvahNight` is the civil date of the last cycle's
  mikvah night. `separatedBy` gives, for local clock times, what separates her then: `niddah` until a hefsek or the
  first deadline for one, `awaiting_hefsek` from that deadline until one, `seven_days`, `onah`, `shailah`, or null while
  she is permitted.
