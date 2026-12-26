# docs/adr: decision records

These rules add to the root AGENTS.md, which applies here too.

Source: ADR 0001. To write one, use the `new-adr` skill.

- An ADR is never rewritten after it is accepted. A changed decision gets a new record, and the old one's
  `Status` line gains "amended by" or "superseded by" with a link. That status line is the only edit allowed,
  besides taking out what docs/rules/privacy.md keeps private.
- The number is the next one free; the file name is the number and the title in lowercase words.
- Sections: `Context`, `Decision`, `Consequences`. Status and date as bullets under the title.
- Say who decided and when when the owner or the rav decided ("The owner decided on 14 December 2026").
- Name the code that carries the decision (classes, tests), so a reader can find it.
- Plain short sentences, in the voice of the existing records. No em dashes.
