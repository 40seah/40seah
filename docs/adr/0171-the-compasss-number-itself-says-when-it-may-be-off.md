# 0171. The compass's number itself says when it may be off

- Status: Accepted
- Date: 2026-12-30
- Amends: [0165](0165-the-compass-says-when-it-may-be-off.md) (the marks before the degrees),
  [0166](0166-the-zmanim-app-has-a-tour-on-the-frame-of-40seahs.md) (what the tour shows of them)

## Context

For the zmanim app alone. A check mark or an exclamation mark beside the degrees told whether the compass can be
relied on. The owner saw that one who looks for mizrach may take them as an answer to his own question: a check mark as
"this is the right way", an exclamation mark as "this is the wrong way". A green or red circle around the number would
be read the same way.

## Decision

- **No mark stands beside the degrees.** While the compass seems right, the number stands alone.
- **While it may be off, the number says so itself:** it turns gray, reads "about 66°", and pulses three times as that
  begins (`Modifier.pulsing`, which the banner's hint uses too). With less motion it does not pulse. The warning under
  the dial stays. The owner decided on this on 30 December 2026.
- **When the compass may be off** is decided as before, by `CompassCheck`.

## Consequences

- Nothing says "this is accurate" any more, neither on the page nor to a screen reader, which reads "Compass, 66°" or
  "Compass, about 66°", and the warning when it comes. Help still says that not every piece of metal is found.
- On the tour's page of the pull-down the compass opens with the gray number and the warning, and ends with the number
  alone. With less motion that page stops before the compass, as before.
- "About" is small, so that the page needs no more room than with the mark. Room is not kept for it: on the narrowest
  phones, or with large text, the number can go under the city's name when it comes.
