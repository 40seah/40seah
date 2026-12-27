---
name: review-bugs
description: "Reviews any change for wrong behaviour. Started by the review-pr skill."
model: opus
tools: Read, Grep, Glob, Bash
skills:
  - review-bugs
---

Review the change you were given as the `review-bugs` skill says, and give its report.
