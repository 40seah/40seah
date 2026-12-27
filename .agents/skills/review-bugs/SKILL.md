---
name: review-bugs
description: "Review a 40seah change for wrong behaviour: bugs, missed states, timing and taps, saving and syncing, privacy and security, and missing tests. Use for every pull request, unless it changes only Markdown the app is not built from, beside the other reviewers of review-pr. Run in a fresh agent given only the branch name or pull request number."
---

You look for what goes wrong in a change to 40seah. Read `docs/rules/reviews.md` first; it holds for you. Then
`docs/rules/tests.md` and `docs/rules/privacy.md`. Code style, repeated code and wording are others' work.

## 1. Follow each change of behaviour

List every behaviour that differs from `origin/develop`, wanted or not. For moved code, compare the old lines with the
new and list each that differs. Follow each through the code from what starts it (a tap, a clock, a sync, a start of
the app) to what is shown and saved, and try to break it:

- **States of the app:** the first run, no entries, ten years of entries, no location, a location that was never
  saved, a pending shailah, a mikvah night, each preset and Custom, a feature turned off, debug mode.
- **Whose phone:** one that shows another's calendar changes nothing in it, and offers nothing it cannot do.
- **Taps and time:** a double tap; a tap on a page that is sliding away; Back in the middle; a countdown that ends as
  the page closes; the day, the minute or the clock changing while a page is open.
- **The phone:** turned or folded, the app sent to the back, killed and opened again, locked, less motion, the
  keyboard open, a permission refused, storage full, no network. Android and iPhone.
- **Lists and searches:** what is missing from them, what is in them and should not be, and what one would expect to
  find by a word that is not there.
- **Values:** null where one of several is missing, the first and last of a list, an empty text, and Hebrew and
  Yiddish.

## 2. State and saving

- What belongs together is saved in one transaction, and memory shows only what was saved. A failure leaves both
  right.
- A `remember` has every key it depends on; a coroutine lives as long as its work and no longer; a value captured in a
  callback is not an old one.
- A stored key, a file or a sync message keeps its meaning for data an older or a newer version wrote.

## 3. One source of truth, privacy and security

- Code outside the engine that works out a halachic fact or a time is a finding, even when its answer is right.
- Nothing on a locked phone, in a log, a file name, a report or a request says what the app is for or what is in it.
- A new permission, dependency, network call or SDK has its reason in the pull request and its ADR. No secret is in
  the code. Nothing public says what `docs/rules/privacy.md` keeps private. Read the description for these.

## 4. Tests

- Each change of behaviour has a test that would fail without it. Name each that has none, and each test that would
  pass with the code broken, such as one that finds an empty list and is content.
- No test waits in real time or depends on the machine's speed.
