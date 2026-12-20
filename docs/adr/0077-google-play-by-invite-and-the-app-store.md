# 0077. The app is on Google Play by invite and on the App Store

- Status: Accepted
- Date: 2026-12-20

## Context

Releases are built and signed by CI on `main` ([0050](0050-releases-from-main.md)), and the bundle is uploaded to
Google Play by hand. The app now has a Google Play listing, `app.fortyseah`, and an App Store listing, id
`6848382223`. On Google Play it is a testing track that only listed Google accounts can install. The owner decided on
20 December 2026 that the README links to both stores, and that people ask for a Google Play invite by email.

## Decision

- **Two store links.** README.md's "Get the app" section has Google's and Apple's official badges, linked to the two
  listings. The badge images are served by Google and Apple, not kept in the repository.
- **Invites by email.** A person who wants the Android app emails invite@40seah.org with the address of their Google
  account, and the owner adds it to the testing track's list in the Play Console. That account then joins at
  `https://play.google.com/apps/testing/app.fortyseah` and installs from the listing.
- **Only for the invite.** An invite email is the one way personal data reaches the project outside a problem report.
  PRIVACY.md says it is used only to add the address to the tester list, and that writing to the same address takes
  it off.

## Consequences

- Nothing in the app changes: it still sends nothing, and the invite happens outside it.
- When the Play listing opens to everyone, the invite note leaves README.md and the "Google Play invites" section
  leaves PRIVACY.md, in a new record.
