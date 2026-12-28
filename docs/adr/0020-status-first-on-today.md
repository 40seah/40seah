# 0020. Today answers "permitted or separated" first

- Status: Accepted, amended by [0064](0064-pages-scroll-where-the-room-is-short.md), amended by [0066](0066-common-parlance-for-halachic-terms.md), amended by [0071](0071-a-quiet-button-while-permitted.md), amended by [0125](0125-the-wait-for-a-hefsek-is-an-outline.md)
- Date: 2026-12-13

## Context

The Today screen is where the app opens, and the question most people open it for is whether they are permitted
right now. The screen answered it weakly. The loudest thing on it was the round button, whose fill is the next
entry to record, so while permitted the screen was mostly a crimson circle, the niddah color. The status itself
was an 8 dp ring and an 18 sp line under the button. Crimson and green are also the pair people with red-green
color blindness most often confuse, so color alone cannot carry the difference.

Mockups of the options are in the project's "Today screen: status at a glance" design canvas.

## Decision

- **A status word above the button**, "Permitted" or "Separated" (Hebrew מותרת / אסורה, Yiddish מותר / אסור), at
  32 sp in the color of the status. Every tone has a text color in `Palette` that `ContrastTest` holds to 4.5:1 on
  the page. 32 sp is a seventh type size, `displaySmall`, used for this word only; ADR 0018's six sizes stay the
  sizes for reading.
- **Permitted differs in shape, not only color.** It has a check mark beside the word and, when the next onah is
  a day or more away, a second line: "for 3 more days". Separated is the word alone.
- **A glow only when separated.** Behind the ring, a soft wash of the tint the day has on the calendar: crimson
  for niddah, amber for the seven days, violet-gray for an onah. A plain screen means permitted. The rule is that
  color around the button means there is something to keep track of. Its strength leaves the ring's track
  visible.
- **No repeated words below.** "Permitted" is no longer a status line, and the next onah line drops its count of
  days, which the second line under the word now gives. In English the niddah line says "Niddah · day 3", as the
  Hebrew and Yiddish already did.
- Color changes between statuses fade over 600 ms, or at once when the phone has animations turned off.
- The button, its fill colors and the ring are unchanged. An outlined button while permitted was considered and
  left out: a solid button is easier to find in a hurry.

## Consequences

- `Palette.tone(tone)` holds every color of a status (ring, track, word, glow), so a new tone is added in one
  place. `Ring.tone` is the status a ring shows; the screen takes its status from it.
- The word is the screen's heading and a polite live region, so a screen reader announces a change of status.
