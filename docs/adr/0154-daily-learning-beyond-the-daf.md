# 0154. Daily learning beyond the daf

- Status: Accepted
- Date: 2026-12-29
- Amends: [0139](0139-the-zmanim-apps-today.md)

## Context

This is for the zmanim app. Its Today had tiles for Daf Yomi, Bavli and Yerushalmi, which KosherKotlin works out. The
owner decided on 29 December 2026 that version 1.0.0 also has Dirshu's Amud Yomi, Mishna Yomis, and the Rambam by one
perek or by three a day. KosherKotlin has none of these.

## Decision

- **The schedules are limudim's** (`io.github.jewnix:limudim-kotlin`), a Kotlin port of Hebcal's `hebcal-learning`,
  under the BSD 2-Clause license. The port is a library of its own, not a module here, since nothing in it is ours. Only
  `zmanim` depends on it.
- **The dapim stay KosherKotlin's,** also where limudim has a schedule for them (ADR 0121).
- **One question for all of them.** `CalendarDay.reading` answers for each `Limud`, the dapim too, in place of a
  function for each daf. It has nothing before a cycle began.
- **Each `Limud` is a tile itself,** so what is learned is listed once. The dapim keep the keys phones have stored.
- **The names are the library's,** English in its Ashkenazi spelling ("Sukkah 37b"). It has the parts of the Rambam in
  English words only ("Vows 6"), and they stay so.
- **The learning moves on at nightfall,** with the Hebrew day, as the daf's tile does.
- **No tile is there at first.** The user adds one from the sheet's Learning group.
- **Hebcal is credited in About,** and the license's text ships inside the app (`META-INF/limudim-kotlin/LICENSE`), as the
  license asks.

## Consequences

`HebrewCalendarTest` holds one day of each to Hebcal's. 40seah shows none of this. A schedule Hebcal corrects comes with
an update of the library. Another cycle that limudim gains is one more `Limud`.
