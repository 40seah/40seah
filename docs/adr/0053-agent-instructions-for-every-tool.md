# 0053. Agent instructions that every coding tool reads

- Status: Accepted; amended by [0119](0119-a-reviewer-for-each-kind-of-fault.md),
  amended by [0137](0137-the-agent-files-are-for-two-apps.md)
- Date: 2026-12-16

## Context

AGENTS.md held the rules agents most often miss, and CLAUDE.md only imported it. The detailed rules for each part of
the code were spread over CONTRIBUTING.md, docs/HELPERS.md and more than fifty ADRs, so an agent changing the engine
or a screen had to find them on its own. The owner asked for strict rules for each part, written once, that work in any
coding tool rather than in one vendor's folder.

The tools differ in what they read (checked 16 December 2026):

- AGENTS.md: Codex and GitHub Copilot read the root file and nested ones. Claude Code reads it when no CLAUDE.md
  exists (from version 2.1.277), and loads a nested AGENTS.md, with the files it links with `@`, when it reads a
  file in that folder. Gemini CLI reads it only when a user sets `context.fileName`.
- Skills in the Agent Skills format: Codex, Gemini CLI and Copilot read `.agents/skills/`; Claude Code reads only
  `.claude/skills/`, and follows a link from there.
- Subagents and hooks: no format is shared between tools.

## Decision

- **AGENTS.md is the one entry point.** CLAUDE.md is gone, since Claude Code reads AGENTS.md itself.
- **Rules live once, beside what they govern.** A rule for one module is in that module's AGENTS.md (`engine`,
  `data`, `docs/adr`). A rule for several modules is a file in `docs/rules/` (screens, text, the shared modules,
  tests, privacy), which each module's AGENTS.md links with `@../docs/rules/<file>.md`. Every nested AGENTS.md says
  that the root one applies too, since Copilot reads only the nearest.
- **Skills live in `.agents/skills/`,** with only the standard fields (`name`, `description`). `.claude/skills` is a
  link to that folder.
- **Reviewers are skills, not subagent files:** `review-pr` and `review-halacha`, run in a fresh agent given only the
  branch name, as CONTRIBUTING.md's review checklist asks. `find-helper` looks for a built-in or helper before code
  is written.
- **The pre-push hook refuses a push to `main`** (ADR 0008), for every tool and every person.

## Consequences

- Claude Code before 2.1.277 sees no project instructions. Gemini CLI users set `context.fileName` to AGENTS.md once.
- A checkout without symbolic links (Windows by default) has no `.claude/skills`; Claude Code there does not see the
  skills. Copilot, which reads both folders, may list each skill twice.
- A reviewer can no longer be limited to reading by its own file; the skill tells it never to edit.
- The owner's release merge to `main` goes through GitHub, or a push with `--no-verify`.
- A rule added to CONTRIBUTING.md or an ADR that agents must follow is also added to the AGENTS.md or `docs/rules/`
  file of the part it governs.
