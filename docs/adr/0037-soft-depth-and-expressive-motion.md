# 0037. Soft depth and springy motion

- Status: Accepted
- Date: 2026-12-14

## Context

ADR 0036 put every tap, control, sheet and motion in shared pieces. The owner then picked a look from the design
canvas: soft depth (row C) with Material 3 Expressive's springy motion and the round button's shape change (row A).
Liquid glass (row D) was not chosen, so there is no blur and no new dependency.

## Decision

- **Motion.** The theme uses `MotionScheme.expressive()`. Every spec still goes through `motion`, so it jumps to its
  end when the phone asks for less motion.
- **Soft depth.** `Modifier.raised` (`parts/Surfaces.kt`) is the one raised surface: the app's one soft shadow
  (`softShadow`, sized by `Sizes.ShadowBlur` and `Sizes.ShadowDrop`) under a white shape with a hairline. It is used by
  a card of rows, the calendar's month sheet and the floating note. The hairline stays because a shadow cannot mark
  an edge on the dark page. The tab bar casts the same shadow upward, and its selected tab sits on a muted pill.
- **The round button.**
  - Its outline says what comes next, as its color does. Sighting is a cookie of nine soft lobes, hefsek one of four
    and mikvah one of twelve, from Material's `MaterialShapes`.
  - When the next action changes, the outline morphs on the theme's spring.
  - Its shadow is its own color, or black on the dark page, where color would glow.
  - It gives a little under a finger and springs back, on top of the theme's ripple.
- **Not taken from the mockups.** The halo's slow breathing, the newest ring segment's pulse and the shape's slow
  spin run without end. They cost battery, and they keep screenshot tests from settling. They can be added later
  behind reduce motion if wanted.

## Consequences

The look lives in `parts/` and `theme/` only: no screen file changed for it beyond moving the month sheet onto
`raised`. A later change of depth or motion is made in `Surfaces.kt`, `Theme.kt` or `RoundButton.kt`.
