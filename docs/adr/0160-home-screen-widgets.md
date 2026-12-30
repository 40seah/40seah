# 0160. Home screen widgets for the zmanim app

- Status: Accepted
- Date: 2026-12-29
- Amends: [0132](0132-the-zmanim-app.md), [0139](0139-the-zmanim-apps-today.md)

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
  added, asks for nothing. `PermissionsTest` holds both apps to it.
- **One alarm a minute, which never wakes a phone that sleeps** (`HomeWidgets`). It is set only while a widget is up.
  Once he wakes the phone it goes off, and the widgets are of now. They are drawn again also after whatever sets his
  alerts again (ADR 0148), such as another city, another shita or a restart. The alarm is at the exact minute by the
  permission the alerts have. Where he refused that one, a widget does not say how long is left, as it could be wrong.
- **The day's list starts at the next zman,** with those before it only as far as there is room for the whole rest of
  the day. It stays where he scrolled it until another zman is next, and then starts from that one.
- **No text is cut.** In a small widget its text gets smaller, down to 12 dp, and parts of it are left out: the title of
  Shabbos, the pictures, or how long is left. Only in a room too small even so is the text smaller than that.
- **The names of the three classes never change once released.** The phone finds by them the widgets he put up.
- **They have no settings of their own,** and go by his place, his shitos and his tiles.

## Consequences

- The app asks for no permission it did not have, and nothing new in it is open to other apps.
- After a change of the phone's text size a widget is right from the next minute.
- What a widget looks like is checked on a phone, by `docker/dev.sh devicetest`, so CI does not run it.
- The iPhone's widgets come later, with the iPhone app. They can read the same `AtAGlance` and `faces`.
- Nothing changes in 40seah.
