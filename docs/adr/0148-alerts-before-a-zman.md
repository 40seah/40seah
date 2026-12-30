# 0148. Alerts before a zman in the zmanim app

- Status: Accepted, amended by [0160](0160-home-screen-widgets.md)
- Date: 2026-12-28
- Amends: [0093](0093-reminders-keep-coming-when-the-app-is-not-opened.md),
  [0132](0132-the-zmanim-app.md), [0139](0139-the-zmanim-apps-today.md),
  [0146](0146-setting-and-showing-notifications-is-in-the-shell-module.md)

## Context

This is for the zmanim app; 40seah has its own reminders. ADRs 0132 and 0139 left alerts for later, and the app asked
for approximate location and nothing else. ADR 0146 moved what both apps need of the phone into `:shell`. The owner
approved the design of the alerts on 28 December 2026, with the permissions they need.

## Decision

- **An alert** is for one zman of the day, or for counting the Omer, up to two hours before it in steps of five minutes
  (`Alert`). The Omer's is at tzeis or after it. He can set as many as he likes, each on or off.
- **His shita, or one for this alert alone.** An alert goes by the shita he goes by and moves with it. One that he sets
  by another keeps it, also where he turned the zman off.
- **`zmanim` works out every ring.** `HalachicClock.rings` gives the moments, counted back from the minute the app shows
  for the zman. The Alerts page, New alert and the phone's alarms all read it. A zman the day does not have, or whose
  time the sun did not give (ADR 0127), does not ring.
- **None on Shabbos and Yom Tov,** from candle lighting to havdalah as the app shows them. The one for the Omer waits
  for havdalah on Motzei Shabbos and Motzei Yom Tov, and comes only while the Omer may still be counted.
- **At the exact minute, and never late.** Android gives a calendar app `USE_EXACT_ALARM`. On Android 12 the user can
  refuse it, and there an alert comes up to ten minutes early (`NotificationTiming.EXACT_OR_EARLIER`), and the
  Alerts page says so, but never before Shabbos is over or before the night of the Omer it is for begins
  (`Ring.notBefore`). One that came due while the phone was off comes when it is on again, unless its zman has passed.
  One that shows leaves by itself then (`AlarmStyle.leavesWhenOver`). Each comes once.
- **What is over does not show,** and `AlarmReceiver` sees to it for both apps. `RemindersModel.mayRemind`, which ADR
  0093 calls `AppModel.mayRemind`, asks only whether it is Shabbos or Yom Tov.
- **Four permissions more:** for notifications, for exact alarms, twice, by the version of Android, and for starting
  after a restart, which clears every alarm. The phone asks about notifications when he saves his first alert.
  There is still no internet permission. `PermissionsTest` lists them.
- **It shows whole on a locked phone:** the zman, its time, how long before it the alert is, the shita it goes by,
  and the name of the place. Nothing in this app has to be discreet. 40seah's notifications stay private
  (`AlarmStyle.isPrivate`), as they were.
- **Where they are.** A bell in the pull-down of Today, alone on the side where a line begins, a row in Settings, and a
  row on a zman's sheet that opens a new alert for it, or the one he has. The owner chose the bell's place.
- **On this phone alone.** They are in the setting `ALERTS`, by `AlertsKeeper`. One that a later version wrote and
  this one cannot read is passed over, and stays stored.

## Consequences

- Alarms for the days ahead are set again when the app is opened, whenever an alert, a shita or the place changes, once a
  day, and after a restart, an update, and a change of the time zone, the clock, the language or the permission for
  exact alarms. A phone that he takes elsewhere goes by the old place until he opens the app, as it reads the
  location only then.
- The words of an alert are read with no screen open, so the texts it uses, the names of the zmanim among them, are
  `Words`, which a screen and a notification both read.
- Google Play asks for a declaration for exact alarms when the app is published.
- The iPhone's side is in `shell` (`IosNotifications`) and is not used here yet: the app has no iPhone version.
- `docker/dev.sh devicetest` runs `AlertDeliveryTest`, which needs a phone, so CI does not.
