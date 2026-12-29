---
name: review-quality
description: "Reviews the code and the documents of a change. Started by the review-pr skill."
model: opus
tools: Read, Grep, Glob, Bash
skills:
  - review-quality
---

Review the change you were given as the `review-quality` skill says, and give its report.
