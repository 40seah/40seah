# 0072. The day card's reasons fold under a Why

- Status: Accepted
- Date: 2026-12-20
- Amends: [0068](0068-tap-a-term-to-see-what-it-means.md)

## Context

ADR 0068 took away the day card's "Why" and showed every reason for an onah under its times, so that the rule's name
in each reason could be tapped to see what it means. A day with two onahs then showed several lines of reasons before
the day's entries and times. The owner found the card cluttered without the Why, and decided on 20 December 2026 to
bring it back folded: each onah row shows only its times and a Why, and tapping it opens the reasons in place, with the
rule names still underlined.

## Decision

- **Folded at first.** Each onah row on the day card shows the onah's name, its times and "Why" at its end. Tapping
  the row opens its reasons in place under the times, one to a line, and tapping again folds them. A day the card moves
  to opens folded, even an onah that crosses midnight into it, since each row is keyed by its day as well.
- **A shared row.** `FoldingRow` in `design/.../parts/Lists.kt` is a row on `RowFrame` with its word always at the
  end of the title's line, and the extra text under the whole row when open, so the word keeps its place. The text is
  a `DetailText`, as a row's detail is, so its terms are underlined, and a tap on a term opens its page without
  folding the row. Screen readers hear the row as expandable through Compose's own expand and collapse actions. A row
  with no reasons to show is a plain row, with no Why.
- **Back comes back to it open.** A term tapped in a bottom card opens its page in place of the card's content
  (ADR 0068). `ExplanationHost` now keeps what that content saved, through Compose's `SaveableStateHolder`, so Back
  comes back to the card as it was left: scrolled, with its rows open. `FoldingRowTest` checks the fold, the actions,
  a term's tap, and Back from a term's page.
- **Text in two parts.** `onahTimes` and `onahReasons` in `ui/.../text/Texts.kt` give the day card's row its two
  parts. Today's Why, opened from the status word, still shows the times and every reason, through `onahText`.
  `ExplanationsScreenshotTest` draws the day card folded and open in each language, and checks that moving to
  the next day folds its rows.

## Consequences

The day card reads quietly again, with the reasons a tap away. Nothing stored changes. The rest of ADR 0068 holds.
