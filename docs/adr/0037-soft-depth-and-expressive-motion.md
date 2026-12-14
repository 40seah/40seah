# 0037. Soft depth and springy motion

- Status: Accepted
- Date: 2026-12-14

## Context

ADR 0036 put every tap, control, sheet and motion in shared pieces. The owner then picked a look from the design
canvas: soft depth (row C) with Material 3 Expressive's springy motion and the round button's shape change (row A).
Liquid glass (row D) was not chosen, so there is no blur and no new dependency.

## Decision

- **Motion.** The theme uses `MotionScheme.expressive()`. Screens and pieces take their specs from
  `MaterialTheme.motionScheme` through `motion`, so they jump to their end when the phone asks for less motion. The
  drawings (the confetti, the pool's ripple) keep their own timings and stand still under reduce motion.
- **Soft depth.** `Modifier.raised` (`parts/Surfaces.kt`) is the one raised surface: the app's soft shadow
  (`Modifier.softShadow`, sized by `Sizes.ShadowBlur` and `Sizes.ShadowDrop`) under a surface-colored shape with a
  hairline. A card of rows, the calendar's month sheet and the floating note use it. The hairline stays because a
  shadow cannot mark an edge on the dark page; it is the cards' light hairline, so the month sheet's edge is a
  little lighter than before. The tab bar casts the same shadow upward, and its selected tab sits on a muted pill.
  Screens may not import a shadow (`DesignRulesTest`).
- **Shadows that are not ours.** The Undo bar and the bottom sheet keep Material's own elevation (ADR 0025), since
  their Material components draw it. The round button casts its own, below.
- **The round button.**
  - Its outline says what comes next, as its color does. Sighting is a cookie of nine soft lobes, hefsek one of four
    and mikvah one of twelve, from Material's `MaterialShapes`, scaled so every outline fits inside the ring.
  - When the next action changes, the outline morphs on the theme's spring. If it changes back before the morph
    ends, the morph runs back the way it came.
  - Its shadow is its own color, or black on the dark page, where color would glow (`Palette.shadowUnder`).
  - It gives a little under a finger and springs back, on top of the theme's ripple. The tap area does not shrink.
- **Not taken from the mockups.** The halo's slow breathing, the newest ring segment's pulse and the shape's slow
  spin run without end. They cost battery and keep screenshot tests from settling. They can be added later behind
  reduce motion if wanted.

## Consequences

The look lives in `parts/` and `theme/`: no screen file changed for it beyond moving the month sheet onto `raised`.
A later change of depth or motion is made in `Surfaces.kt`, `Theme.kt` or `RoundButton.kt`.
