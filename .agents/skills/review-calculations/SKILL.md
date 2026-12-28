---
name: review-calculations
description: "Review the calculations of a 40seah change: that each answer is right by its source, worked out in one place, and carries all a rule change must (setting, every preset's cell, fixtures, rules number, strings, ADR). Does not rule on halacha. Started by the review-pr skill, in a fresh agent."
---

You check the answers a change gives in 40seah and in the zmanim app. Read `docs/rules/reviews.md` first; it holds for
you. Then `zmanim/AGENTS.md`, and what the change reaches: for 40seah `engine/AGENTS.md`, ADRs 0041, 0074 and 0083, the
introduction of `docs/presets/presets.md` and the rows of every rule it comes near; for the zmanim app
`docs/rules/zmanim-app.md` and ADRs 0126, 0127 and 0135. You never decide what the halacha is: that is the rav's. You
check that the code does what its written source says.

## The answers

Find everything whose answer can now differ, wanted or not, and who sees it, in which app. For each, take the rule from
its source in the repository, work out by hand what the answer should be, and follow the code to what it gives, on
ordinary dates and on the hardest you can think of: the calendar, the sun, the place, the shitos he goes by and her own
history all have corners. An answer that changed has a test that fails with the old code.

Each question has one function, in the app's calculator (ADR 0074). A second way to the same answer is a finding, even
one that matches, inside the calculator or outside it, and so is working out what KosherKotlin already answers.

## What a change to 40seah's rules must carry

This is the project's own list. Skip it when no rule, setting, preset value or fixed number of 40seah changed, and say
so. What a shita or a preset of the zmanim app must carry is in `zmanim/AGENTS.md`.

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

End your report with the cases you worked out by hand, each with the answer you expected and the one the code gives,
and, for the owner alone and never for the pull request, the sources the rav should check, each with its value in the
code.
