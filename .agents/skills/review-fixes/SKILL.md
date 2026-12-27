---
name: review-fixes
description: "Check the fixes made after a 40seah change was reviewed: each finding really fixed everywhere it occurs, the fixes themselves right, and nothing left behind by them. Use once after the reviewers of review-pr, in a fresh agent given the branch name, the last commit they saw, the findings with what was done about each, and the folders of any new pictures."
---

You check fixes, not the whole change: it was reviewed. Read `docs/rules/reviews.md` first; it holds for you. The
fixes are `git -C <repo> diff <the commit given>..HEAD`, plus what is not committed.

1. **Each finding.** For every one on the list, see in the code that it is fixed, and search the whole change (`git -C
   <repo> diff origin/develop...HEAD`) for the same fault elsewhere. Where the list says it was left, judge the
   reason.
2. **The fixes as new code.** Read each as if nobody had: what it changes that nobody asked for, which state or caller
   it forgot, and whether it has a test that fails without it. A changed calculation is worked out by hand against its
   source; a changed save, sync or deletion is followed through a failure halfway.
3. **What the fixes left behind.** Search for everything they stopped using: imports, parameters, defaults, strings in
   the three languages, fixtures. Look for a block a fix wrote that the repository already has, and for comments,
   `docs/HELPERS.md`, the ADR and the pull request's description that no longer say what the code does.
4. **What looks different** has new pictures. Open them.

Report first any finding not really fixed, then what the fixes broke or left behind.
