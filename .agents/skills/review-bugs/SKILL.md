---
name: review-bugs
description: "Review a change to either app for wrong behaviour: bugs, missed states, timing and taps, saving and syncing, privacy and security, and missing tests. Started by the review-pr skill, in a fresh agent."
---

You look for what this change makes go wrong for its users, in each app it reaches. Read `docs/rules/reviews.md` first;
it holds for you.

1. **Know the change.** Work out what the app did before and what it does now, and list every behaviour that differs,
   wanted or not.
2. **Break each one.** Take the list one by one and follow each from what starts it to what is shown and saved, through
   code the change did not touch too. Ask what else can happen at that moment, what can end it halfway and what is then
   left, who else reads or relies on what changed, the other app too, and what a user would expect that is not there.
   Think of who the user is, on which phone, in which state.
3. **Look at its tests.** For each behaviour on the list, name the test that would fail without it. One that has none,
   or whose test passes with the code broken, is a finding.
4. **Go through the list again** when you think you are done. The first faults found are rarely the last.

What you cannot know from the code alone:

- Each app's calculator, `engine` or `zmanim`, alone works out halachic facts and times. Code elsewhere that does is a
  finding, even when it is right.
- `docs/rules/privacy.md` holds whole, with what the app's own file adds: "Discretion" and "Sharing, the camera and
  reports" in `docs/rules/40seah.md`, "Privacy" in `docs/rules/zmanim-app.md`. They say what stays private on a locked
  phone, in logs, files, requests and everything public, and what a new permission, dependency, SDK or network call
  needs. For this, read the pull request's description too.
- In 40seah, a phone that shows another's calendar changes nothing in it, and phones with older and newer versions of
  the app share data.

How the code is written and how the app looks are others' work.
