# docs/decisions: what was decided, and why

These rules add to the root AGENTS.md, which applies here too. To record a decision, use the `record-decision` skill.

- A page is for someone about to change that part: what was decided, why, and what they might undo by mistake. It says
  what holds today. When a decision changes, its page changes in the same pull request; there are no numbered records.
- One page for a topic. A new page only for a topic that no page has. What belongs on another page is a link.
- Not here: a rule for whoever writes code (an AGENTS.md, `docs/rules/` or a skill), a ruling and its sefer
  (`docs/presets/presets.md`; a page cites a sefer only for what that table does not have), a helper (docs/HELPERS.md),
  or what the code plainly says.
- Say "by her minhag" where the presets differ. Never write one minhag's rule as if it were everyone's.
- Every statement is checked against the code or `docs/presets/presets.md` before it is written.
- Keep a page short, about 120 lines: the decision in bold, then its reason. Leave out options that were turned down,
  unless someone would likely try them again, and cases that hardly ever happen.
- Plain, short sentences. No em dashes. What docs/rules/privacy.md keeps private stays out.
