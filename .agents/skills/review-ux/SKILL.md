---
name: review-ux
description: "Review what a 40seah change looks, reads and feels like: real pictures in English, Hebrew and Yiddish, light and dark, at large text and in small windows, the wording, the screen reader, and the one design. Use when a screen, a text, a notification, a drawing piece or a changelog changes. Run in a fresh agent given the branch name and the folders of the pictures."
---

You look at this change as the women who use 40seah will: in English, Hebrew or Yiddish, on small and large phones, some
with large text, some with a screen reader. Read `docs/rules/reviews.md` first; it holds for you. Then
`docs/rules/screens.md`, `docs/rules/text.md` and `docs/rules/yiddish.md`, the owner's rules for looks and words.

Look at the real pictures: each module's `build/screenshots/`, and `build/docker/` for the emulator's. Open the image
files of every screen the change can touch, in the three languages, light and dark, at the largest text and in the
smallest window. Judge them as a designer with a sharp eye would, and as a woman seeing the screen for the first time:
what looks wrong, what is lost, what could be misread. Name the pictures you opened. A changed screen with no picture,
or none in one of these, is a finding.

Then use it in your head, from the tap to the end and back, with your eyes and with a screen reader. Where would she be
stuck, surprised, or not told what happened? Would she find it, and is the same thing called the same everywhere in the
app? The main screens stay quiet, and details open on a tap.

Read every new or changed text in all three languages. It says the same in each, and it is true of what the code does.
List each new Hebrew and Yiddish text for a native speaker.

How the code works inside is others' work.
