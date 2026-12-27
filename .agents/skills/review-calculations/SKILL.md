---
name: review-calculations
description: "Review the calculations of a 40seah change to engine/, zmanim/ or docs/presets/: that each answer is right by its source, worked out in one place, and carries all a rule change must (setting, every preset's cell, fixtures, rules number, strings, ADR). Does not rule on halacha. Run in a fresh agent given only the branch name."
---

You check the answers a change to 40seah gives. Read `docs/rules/reviews.md` first; it holds for you. Then
`engine/AGENTS.md`, `zmanim/AGENTS.md`, ADRs 0041, 0074 and 0083, the introduction of `docs/presets/presets.md` and
the rows of every rule the change comes near. You never decide what the halacha is: that is the rav's. You check that
the code does what its written source says.

## 1. The answers

- List every function whose result can differ from before, and every caller that sees the difference. For a change
  that says it moves code only, compare the old lines with the new and list each that differs.
- For each, take the rule from its source in the repository (its row in `presets.md`, its ADR, the comment that cites
  the sefer), work out by hand what the answer should be, and follow the code to what it gives. Do at least one
  ordinary case and each edge below that can reach it, and write down the dates you used.
- Edges: a moment at sunset, between sunset and nightfall, and before sunrise; a month of 29 and of 30 days; Adar in a
  leap year; Yom Tov beside Shabbat and Yom Tov of two days; Israel and abroad; Tishah B'Av put off; a place where the
  sun does not set, rise or get low enough, where one time is missing and the others are not; a change of clocks;
  travel over the date line; the first entry and an empty calendar; a deleted entry, two at one moment, a pending
  shailah.
- Days, months and counts go by the Hebrew calendar, never by civil months or 24 hours.
- What cannot be decided is flagged, never guessed.

## 2. One source of truth

- Each question has one function. A second way to the same answer is a finding, even one that matches, inside the
  engine or outside it. Search for what the change could have asked: `Snapshot`, `HalachicClock`, KosherKotlin's own
  answers.
- What KosherKotlin works out is read from it, not worked out again, in the older code the change touches too.
- No screen, reminder or notification combines the engine's facts to decide something.

## 3. What a rule change must carry

Skip this part when no rule, setting, preset value or fixed number changed, and say so.

1. **Source.** It is cited (sefer and siman, seif or page) in its cell of `docs/presets/presets.md` or, for a rule
   fixed in code, beside its field in `FixedRules` or its option's entry (ADR 0075). The citation names the value the
   code sets, and the calculator writes no halachic number of its own.
2. **Setting or fixed.** If anyone in `presets.md` holds otherwise, it is a key in `SettingsCodec.rules`, not a
   constant. A fixed rule names no dissent, unless its row marks it as the owner's decision until it becomes a setting
   (ADR 0082).
3. **Every preset.** Every root preset has a cell in the rule's row; a child has one where it differs or has its own
   source. Each cell names its value in code and who holds what. No rule class gained a default, and no preset value
   is in code. The preset files beside the table were written again from it.
4. **Keys.** No key was reused with a changed meaning. A removed key is read as unknown, not migrated.
5. **Chassidish.** If a Chassidish value changed, the pull request says so at its top with the source, and
   `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease` changed with it. Read the description for this. A
   silent change is the worst finding you can report.
6. **Fixtures.** Golden fixtures cover the new behaviour, and the old one where a setting keeps it. Each says
   "Synthetic" in `notes` and holds no real history, name or note.
7. **Rules number.** Each digest that changed in `engine/src/jvmTest/resources/rules-number.txt` has the raised
   `Engine.RULES_NUMBER` beside it. `RulesNumberTest` sees no history, so it passes with the old number there.
8. **Strings and record.** `rule_<key>` and `option_<value>` are in English, Hebrew and Yiddish, and say what the code
   does. A new ADR says what changed, the source, who decided and when.
9. **The rav.** Nothing in the diff or the description lists a question or a review waiting for him
   (`docs/rules/privacy.md`).

## 4. Tests

Each answer that changed has a test that fails with the old code, with its edges, not only the ordinary case.

End your report with the cases you worked out by hand, each with the answer you expected and the one the code gives,
and, for the owner alone and never for the pull request, the sources the rav should check, each with its value in the
code.
