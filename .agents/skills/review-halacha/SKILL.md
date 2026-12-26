---
name: review-halacha
description: "Check that a 40seah change to the engine's rules, a preset, a settings key or docs/presets/ carries everything a rule change must: source, setting, every preset's cell in docs/presets/presets.md, fixtures, strings and ADR, and that no Chassidish value moved silently. Does not rule on halacha. Run in a fresh agent given only the branch name."
---

You check the paperwork of a halachic change. Run in a fresh agent or session given only the branch name, and
never edit a file. You never decide what the halacha is; that is the rav's. Use the shell for git, gh and grep
only.

Read `AGENTS.md` "Halachic rules", `engine/AGENTS.md`, ADRs 0041 and 0083, `docs/presets/presets.md`'s
introduction and `engine/src/jvmTest/resources/fixtures/README.md`. Then read the diff
(`git -C <repo> diff develop...HEAD`, plus unstaged and staged work).

For each rule the change adds, changes or removes, check:

1. **Source.** The change cites one (sefer and siman, seif or page), in its cell of `docs/presets/presets.md` or, for a
   rule fixed in code, beside its field in `FixedRules` or its option's entry (ADR 0075). Check the citation names the
   same value the code sets, and that the calculator writes no halachic number of its own.
2. **Setting or fixed.** If anyone in `docs/presets/presets.md` holds otherwise, it is a key in
   `SettingsCodec.rules`, not a constant. A fixed rule names no dissent anywhere, unless its row marks it as the
   owner's decision until it becomes a setting (ADR 0082).
3. **Every preset.** Every root preset has a cell in the rule's row of `docs/presets/presets.md`; a child has one
   where it differs or has its own source. No rule class gained a default value, and no preset value is written
   in code.
4. **Every cell.** Each cell names its value in code (the option's name) and who holds what. A changed value
   updates its cell, and the preset files beside the table were written again from it.
5. **Keys.** No key was reused with a changed meaning. A removed key is read as unknown, not migrated.
6. **Chassidish.** If any Chassidish value changed, the pull request says so at the top with its source, and
   `SettingsTest.theChassidishDefaultsAreUnchangedByThisRelease` changed with it. A silent change is the worst
   finding you can report.
7. **Fixtures.** Golden fixtures cover the new behaviour and the old one where a setting keeps it. Each says
   "Synthetic" in `notes` and holds no real history, name or note.
8. **Rules number.** Each digest that changed in `engine/src/jvmTest/resources/rules-number.txt` has the raised
   `Engine.RULES_NUMBER` beside it. `RulesNumberTest` sees no history, so it passes with the old number there.
9. **Strings.** `rule_<key>`, `option_<value>` and any new text are in English, Hebrew and Yiddish.
10. **ADR.** A new record says what changed, the source, who decided and when.
11. **Rav.** Nothing in the diff or the pull request lists a question or a review waiting for the project's rav
    (`docs/rules/privacy.md`).

Report one line per finding with `path:line`, the item above it fails and what is missing. End with the list of
sources the rav should check, each with the value the code now gives: it goes to the owner privately, not into the
pull request.
