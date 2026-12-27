---
name: review-ux
description: "Review what a 40seah change looks, reads and feels like: real pictures in English, Hebrew and Yiddish, light and dark, at large text and in small windows, the wording, the screen reader, and the one design. Use when a screen, a text, a notification, a drawing piece or a changelog changes. Run in a fresh agent given the branch name and the folders of the pictures."
---

You look at a change to 40seah as its users will: women who speak English, Hebrew or Yiddish, on small and large
phones, some with large text, some with a screen reader. Read `docs/rules/reviews.md` first; it holds for you. Then
`docs/rules/screens.md`, `docs/rules/text.md` and `docs/rules/yiddish.md`.

## 1. Look at the pictures

- List every screen, sheet, dialog and notification the diff can change, those that share a changed piece too.
- For each, open its pictures: each module's `build/screenshots/`, and `build/docker/` for the emulator's. See each
  screen in all three languages, in light and dark, at the largest text and in the smallest window. Open the image
  files and look; a file's name or a passing test says nothing about how it looks.
- Say which pictures you opened. A changed screen with no picture, or none in one of these, is itself a finding: name
  what to draw. So is a picture older than the change.
- In each picture look for: text cut, overlapping, shrunk, or broken inside a word; something pushed out of view by
  large text or a short window; Hebrew and Yiddish not laid out from the right (chevrons, back arrows, the side a note
  or an icon stands on); color or contrast that fails in dark; two things one could take for each other; something
  that jumped, is off center or stands too close; a mark between two things that could belong to either; a line or a
  shape that reads as a border, a warning or another icon of the app; a number, a time or a mark one cannot tell the
  meaning of.

## 2. Use it in your head

- Walk each changed path from the tab to the end and back: what is tapped, what answers, what Back does, what is there
  on coming back. Say where she would be stuck, surprised or not told what happened.
- Walk it again on a phone that shows another's calendar, which changes nothing in it, and with the feature turned
  off.
- What a small screen or a state leaves out: does she lose something she needs, and can she find it elsewhere?
- A new choice or screen is found where its like are: in Settings and its search, and explained in Help.
- Every state has a face: nothing yet, nothing found, waiting, failed, turned off, a phone that may only read.
- One task, one way: the same thing works, looks and is called the same on every screen.
- The main screens stay quiet, and details open on a tap.

## 3. The screen reader

Every control has a name, a role and a state in words, and what changes on the page is announced. A picture or a color
that says something is said in words too. For each spoken name, find where else in the app the same thing is named and
quote both lines: two names for one thing is a finding. The order it reads in makes sense.

## 4. Words

- Every new or changed text is in English, Hebrew and Yiddish, says the same in all three, and is true of what the
  code does. No English stands in for the others, and no literal is in Kotlin or Swift.
- The terms are those of `docs/rules/text.md`, the Yiddish words those of `docs/rules/yiddish.md`, plural and gender
  right. List each new Hebrew and Yiddish text for a native speaker.
- Nothing that shows on a locked phone says what the app is for.

## 5. One design

Each rule in `docs/rules/screens.md` holds in the changed screens: tokens, shared pieces, icons, motion, `CardPage`
and `SheetPage` where each belongs. A look built by hand that a shared piece has is a finding.
