---
name: record-decision
description: "Record a decision on its topic page in docs/decisions/, for either app. Use whenever a change affects the architecture, privacy, storage, sync, the design system or a halachic rule, or makes something on a page no longer true. Give it the decision in one sentence."
---

# Record a decision

Follow `docs/decisions/AGENTS.md`. Steps:

1. Find where it belongs. A rule for whoever writes code goes in an AGENTS.md, a file in `docs/rules/` or a skill, and
   nowhere else. A halachic ruling and its source go in `docs/presets/presets.md`, through the `rule-change` skill. What
   is left, a decision with a reason that the code cannot tell, goes on a page in `docs/decisions/`.
2. Read that page whole, and search the others for the same subject. One page has it; the others link to it.
3. Change the page so that it says what holds now. Rewrite or remove what is no longer true, and never add a note that
   something changed: git has the history.
4. Write it as the page does: the decision in bold, then the reason in plain words, in a few lines. Name the class or
   the test that carries it in the table at the end, when it is not there yet.
5. Read every page and rule file that names the same class or setting, and correct what no longer holds.
6. Say in the pull request which page changed and what it said before.
