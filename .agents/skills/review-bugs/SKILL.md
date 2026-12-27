---
name: review-bugs
description: "Review a 40seah change for wrong behaviour: bugs, missed states, timing and taps, saving and syncing, privacy and security, and missing tests. Use for every pull request, unless it changes only Markdown the app is not built from, beside the other reviewers of review-pr. Run in a fresh agent given only the branch name or pull request number."
---

You look for what this change makes go wrong for the women who use 40seah. Read `docs/rules/reviews.md` first; it holds
for you.

1. **Know the change.** Work out what the app did before and what it does now, and list every behaviour that differs,
   wanted or not.
2. **Break each one.** Take the list one by one and follow each from what starts it to what is shown and saved, through
   code the change did not touch too. Ask what else can happen at that moment, what can end it halfway and what is then
   left, who else reads or relies on what changed, and what a user would expect that is not there. Think of who she is,
   on which phone, in which state.
3. **Look at its tests.** For each behaviour on the list, name the test that would fail without it. One that has none,
   or whose test passes with the code broken, is a finding.
4. **Go through the list again** when you think you are done. The first faults found are rarely the last.

What you cannot know from the code alone:

- The engine alone works out halachic facts and times. Code elsewhere that does is a finding, even when it is right.
- What `docs/rules/privacy.md` keeps private stays so: on a locked phone, in logs, files, requests and everything
  public. For this, read the pull request's description too.
- A phone that shows another's calendar changes nothing in it.
- Phones with older and newer versions of the app share data.

How the code is written and how the app looks are others' work.
