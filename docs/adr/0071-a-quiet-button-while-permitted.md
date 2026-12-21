# 0071. A quiet button while permitted

- Status: Accepted
- Date: 2026-12-20
- Amends: [0020](0020-status-first-on-today.md), [0037](0037-soft-depth-and-expressive-motion.md)

## Context

The round button's fill is the next entry to record (spec, "One way to add"). While permitted the next entry is a
sighting, so most days Today was a large crimson button, the niddah color, with a crimson shadow that read as a glow
around it. ADR 0020 moved the status into a word above the button but kept the button's fill, and the owner found the
crimson button annoying on 20 December 2026. Three looks were rendered for permitted: a pale crimson face, a gray face
with a crimson label, and a plain face with no crimson at all. The owner chose the pale crimson face the same day: it
still hints what comes next, at a lower emphasis.

## Decision

- **A quiet face while permitted.** While the ring is the green countdown, the face is a pale wash of the sighting's
  color, `StatusColors.quietSighting`, with a crimson label, `onQuietSighting`. This is the lower emphasis that
  Material calls a tonal button. It keeps its nine-lobed outline, its soft depth and its shadow, which now takes the
  pale color, so no crimson halo is left around the button while permitted.
- **The tone owns it.** `ToneColors.face` holds a tone's face and label as `FillColors`, the same pair
  `Palette.fillColors` gives an entry type; only `Tone.PERMITTED` has one, and every other tone keeps the next entry's
  own fill. `RoundButton` takes the face from its ring's tone, so the day card's button, which has no ring, keeps the
  full fill. A permitted status always has a sighting next: the engine's `status` counts a permitted period as out of
  a cycle, and out of a cycle the next entry is a sighting.
- **Read where it is lit.** The face's highlight and shade change it under the label, so the label is held to 4.5:1
  on the drawn face around it (`ScreenshotTest.theQuietLabelReadsOnItsLitFace`), not only on the flat color.
  `ContrastTest` holds the face to `TINT_CONTRAST` against the page, as a calendar tint, in both themes.
- **It fades.** The face, its shadow and its label fade with the status, as the word and glow do, through
  `fadingColor`, where before the fill changed at once. `ScreenshotTest.theFaceIsQuietOnlyWhilePermitted` reads the
  face with the green ring, another ring and none.

## Consequences

Permitted days now look calm: a green word, a green ring and a pale button. Once she is apart the button is the full
crimson, amber or blue as before, so a change of status still shows on the button. Nothing stored changes.
