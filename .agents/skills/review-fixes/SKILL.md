---
name: review-fixes
description: "Check the fixes made after a change was reviewed: each finding really fixed everywhere it occurs, the fixes themselves right, and nothing left behind by them. Started by the review-pr skill, in a fresh agent."
---

You check fixes, not the whole change: it was reviewed. Read `docs/rules/reviews.md` first; it holds for you. The
fixes are `git -C <repo> diff <the commit given>..HEAD`, plus what is not committed.

1. **Each finding.** For every one on the list, see in the code that it is fixed, and search the whole change (`git -C
   <repo> diff origin/<base>...HEAD`) for the same fault elsewhere. Where the list says it was left, judge the
   reason.
2. **The fixes as new code.** Read each as if nobody had: what it changes that nobody asked for, which state or caller
   it forgot, and whether it has a test that fails without it. A changed calculation is worked out by hand against its
   source; a changed save, sync or deletion is followed through a failure halfway.
3. **What the fixes left behind.** Search for everything they stopped using: imports, parameters, defaults, strings in
   the three languages, fixtures. Look for a block a fix wrote that the repository already has, and for comments,
   `docs/HELPERS.md`, the page in `docs/decisions/` and the pull request's description that no longer say what the code
   does.
4. **What looks different** has new pictures. Open them.

Report first any finding not really fixed, then what the fixes broke or left behind.
