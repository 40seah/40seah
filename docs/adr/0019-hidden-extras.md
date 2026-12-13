# 0019. Hidden extras: the pool in About and the countdown on Today

- Status: Accepted
- Date: 2026-12-13

## Context

The app's name, 40seah, comes from the forty seah of water a mikvah holds. Two small hidden touches were asked
for: one that explains the name, and a private celebration for the couple. The second touches the most sensitive
subject in the app, so it needs firm limits.

## Decision

- **About and the pool.** Settings gains an About card with the version and the license. Each tap on the version
  pours one seah into a small pool; at 40 it ripples and says that 40 seah is roughly 330 to 575 liters (Rav Chaim
  Naeh's shiur to the Chazon Ish's). The count lives only while the card is open.
- **Links in About.** The card also opens the project's code and its issues page on GitHub, outside the app
  (Compose's `LocalUriHandler`), only when tapped. The app itself sends nothing. On a phone with no browser the
  tap does nothing.
- **The countdown on Today.** Holding an empty part of the Today screen for five seconds arms a countdown from 5,
  shown as a small number in the corner; each tap counts it down, and at zero hearts and confetti fall with the
  line "Kiyum mitzvas onah! 🎉". Ten seconds without a tap disarms it. Taps on the round button, the Undo bar
  and other controls never reach it, so it cannot clash with them.
- It works only while permitted: the green countdown ring, with no onah, bedikah or open shailah. At any other
  time the hold does nothing and an armed countdown is dropped.
- **Nothing is stored.** No entry, setting, log, notification, export or backup ever records that it ran. Its
  state is held in memory by the screen and is gone when the screen is.
- With animations turned off on the phone (`Platform.reduceMotion`), the pool and the hearts are drawn still.

## Consequences

- The text lives in `strings_extras.xml` in each language; `StringsTest` now reads every resource file.
- Nothing about either extra shows on a locked phone or in a notification.
