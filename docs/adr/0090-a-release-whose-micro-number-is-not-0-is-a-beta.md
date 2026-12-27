# 0090. A release whose micro number is not 0 is a beta

- Status: Accepted,
  amended by [0115](0115-an-apps-frame-in-a-module-of-its-own.md)
- Date: 2026-12-21
- Amends: [0073](0073-whats-new-after-an-update.md)

## Context

Versions are `major.minor.micro` (0.1.3). Nothing told a user which releases were still being tried out, and the
What's new card (ADR 0073) showed only the notes. The owner decided on 21 December 2026 that every version whose
micro number is not 0 is a beta, and asked that What's new say so at the top.

## Decision

- **Which release is a beta.** One whose third number is not 0: 0.1.3 and 1.0.12 are betas, 0.2.0 and 1.0 are not.
  `ReleaseNotes.beta` in `ui/.../model/WhatsNew.kt` decides it from the section's version; `WhatsNewTest` checks it.
- **The note.** When the newest release in the card is a beta, `WhatsNewList` opens with a `Note` saying "You are
  using a beta version of the app, and things may change." (`whats_new_beta`, in English, Hebrew and Yiddish).
  `WhatsNewModelTest.aBetaReleasesNotesOpenWithTheBetaNote` checks it on the card.

## Consequences

Users updating to a beta see the note above its notes, after an update and from Settings, About. Choosing a release's
number now also chooses whether it is a beta (CONTRIBUTING.md, step 5). Nothing stored changes.
