# 0160. Home screen widgets for the zmanim app

- Status: Accepted
- Date: 2026-12-29
- Amends: [0132](0132-the-zmanim-app.md), [0139](0139-the-zmanim-apps-today.md),
  [0148](0148-alerts-before-a-zman.md)

## Context

For the zmanim app alone, on Android. ADRs 0132 and 0139 left the home screen widget for later. The owner chose the
look, the app's own sky, and approved the design on 29 December 2026, with no internet and no new permission.

## Decision

- **Three widgets:** the next zman (`NextZmanWidget`), the zmanim he picked for Today as a list (`DayZmanimWidget`), and
  the candle lighting and end of the coming Shabbos or Yom Tov (`ShabbosWidget`). A tap opens Today.
- **They work nothing out.** `HalachicClock.atAGlance` in `:zmanim` gives one answer for all three, `AtAGlance`: what
  Today shows, and the few facts it lacks. `faces` in `:luach-ui` gives it words and pictures with the functions the
  banner uses, such as `matterWords`. `composed` reads them with no screen open.
- **Android's own `RemoteViews`, and not Jetpack Glance.** Glance brings in WorkManager, whose manifest asks to see the
  state of the network, to keep the phone awake and to run in the foreground. `core-remoteviews`, the one library
  added, asks for nothing. `PermissionsTest` checks that the project has no other library for widgets.
- **One alarm a minute, which never wakes a phone that sleeps** (`HomeWidgets`). It is set only while a widget is up.
  Once he wakes the phone it goes off, and the widgets are of now. They are drawn again also after whatever sets his
  alerts again (ADR 0148), such as another city, another shita or a restart.
- **At the exact minute, by the permission the alerts have** (ADR 0148). The alarm goes off also while the phone saves its
  battery. From Android 12 on the app may then have 72 such alarms an hour, its alerts among them, and the widgets need
  60. Before that Android lets one through only every nine minutes or so.
- **Where a minute may come late, a widget does not say how long is left,** as "in 42 min" would be wrong
  (`eachMinuteIsOnTime`): where he refused exact alarms, and before Android 12 while the phone saves its battery. What a
  widget said when the battery saver came on stays until the next alarm.
- **A second alarm, ten minutes on, is not exact.** When he takes the permission back, Android 12 ends the app and drops
  its exact alarms, and tells it nothing. This one stays, and has the widgets drawn without the time left. Each minute
  it is set further on, so it comes only where the minute's did not. The daily one that sets the alerts again would be
  too late for this.
- **A widget that fails to be drawn stays as it was,** and the app and the other widgets go on. Android's own log on the
  phone then has what kind of failure it was and where, and nothing of his.
- **The sky is no larger than Android takes.** It refuses a widget whose pictures have more than six bytes for each pixel
  of the screen, in all sizes together. So a plain sky is one pixel wide and stretched, and any other has at most a
  third of the screen's pixels.
- **The day's list starts at the next zman,** with those before it only as far as there is room for the whole rest of
  the day. It stays where he scrolled it until another zman is next, and then starts from that one.
- **No text is cut.** In a small widget its text gets smaller, down to 12 dp, an AM or PM included, and parts of it are
  left out: the title of Shabbos, the pictures, how long is left, or the zman that has passed. Only in a room too small
  even so is the text smaller than that. The app sets each size, never Android's own fitting: a home screen may give a
  little less room than it tells of, and the texts would then stay tiny.
- **The city is there where it has room,** by the name that Today has under its date: beside the line under the time in a
  large widget of the next zman, or under that line, beside the Hebrew date over the day's list, and under the title of a
  large widget of Shabbos. Nothing gives way for it. Where a text would get smaller, or the day's arc would have to go,
  the city is left out. A row and a square never have it.
- **The candles of a Shabbos right after Yom Tov.** From its lighting time until shkiah, the widget of Shabbos shows a
  lighting as passed. At shkiah it goes on to the next that must be before shkiah, such as Friday's when Yom Tov is on
  Thursday and Friday, with its day. The last one stays, as passed. Where the sun never sets, shkiah is the one that the
  lighting is counted from. Where there is none, as where the sun never rises, the first lighting stays. Candles lit after
  nightfall, for a second night or on Motzei Shabbos, are never on it.
- **A short name says what its time is.** A small widget has nothing else beside the time, so it says "The fast begins" or
  "The fast ends", and not "Fast", which stays the name beside the banner's dots.
- **What has passed is paler, by a color of its own and not by alpha,** and the zman before says that it has passed, as
  "Chatzos halaylah 11:57 PM" could be tonight's. A zman over by his shita alone has a caution's colors and its mark,
  also in the day's list.
- **The names of the three classes never change once released.** The phone finds by them the widgets he put up.
- **They have no settings of their own,** and go by his place, his shitos and his tiles.

## Consequences

- The app asks for no permission it did not have, and nothing new in it is open to other apps. The one for the exact
  minute, which ADR 0148 asks for the alerts alone, now serves the widgets too.
- After a change of the phone's text size a widget is right from the next minute.
- What a widget looks like is checked on a phone, by `docker/dev.sh devicetest`, so CI does not run it.
- The iPhone's widgets come later, with the iPhone app. They can read the same `AtAGlance` and `faces`.
- Nothing changes in 40seah.
