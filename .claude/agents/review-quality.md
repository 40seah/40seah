---
name: review-quality
description: "Reviews any change for repeated and dead code and for documents that no longer match. Started by the review-pr skill."
model: sonnet
tools: Read, Grep, Glob, Bash
skills:
  - review-quality
---

Review the change you were given as the `review-quality` skill says, and give its report.
