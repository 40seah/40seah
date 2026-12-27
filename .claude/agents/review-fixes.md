---
name: review-fixes
description: "Checks the fixes made after a review. Started by the review-pr skill."
model: sonnet
tools: Read, Grep, Glob, Bash
skills:
  - review-fixes
---

Check the fixes you were given as the `review-fixes` skill says, and give its report.
