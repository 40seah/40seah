# 0146. Setting and showing notifications is in the shell module

- Status: Accepted, amended by [0148](0148-alerts-before-a-zman.md)
- Date: 2026-12-28
- Amends: [0040](0040-iphone-platform.md),
  [0110](0110-location-and-phone-services-in-the-shared-modules.md),
  [0115](0115-an-apps-frame-in-a-module-of-its-own.md)

## Context

ADR 0115 left reminders in 40seah's own modules: what the two apps remind of differs, and so does every word. It said
that what is the same underneath is cut out when the zmanim app gets its alerts. The owner decided on 28 December 2026
that it gets them, on Android and in the code for the iPhone, and that this part comes first, in a change of its own
that alters nothing in 40seah.

## Decision

- **An app hands the phone a list.** `PhoneNotification` (`:shell`) is one notification: its words, opened and on a locked
  phone, its moment or its time on the phone's own clock, until when it may show, how near its time it has to come, and
  what its button hands back. What to remind of, when, and in which words stays each app's own; 40seah's
  `scheduledReminders` and `backupReminders` make the list.
- **Android.** `PhoneAlarms` sets the list in place of the last one, shows each notification, and renews the list once a
  day. `AlarmReceiver` is what the phone wakes; an app's own is an empty class, and its `Application` is the `AlarmApp`
  that answers whether a notification may still show and what its button does.
- **The names of a released app stay.** An update finds the alarms that the version before it set by the receiver's
  class, the action and the request code, and reads their extras. An app gives its own names in an `AlarmStyle`, and
  40seah's are the ones it had. `ReminderDeliveryTest` has them written out, the Done button's too.
- **The iPhone.** `IosNotifications` asks iOS for permission, sets the list ahead (ADR 0040) and hands the button back.
  40seah's `IosReminders` keeps its categories, its button and what Done does.
- **How near its time.** `NotificationTiming` is exact or about. Android may refuse exact alarms; an exact one then comes
  up to ten minutes late, as one about its time does.
- **What the phone must allow** is asked and shown the same way in both apps: `PhoneReminders`, `AndroidReminders` and
  `ReminderPermissions`. The app names the first row, and keeps what the user says of a list no app can read.

## Consequences

- Nothing changes for 40seah's user: the same notifications at the same moments, with the same words, on an updated
  phone too.
- The tests of alarms and notifications need a phone, so `docker/dev.sh devicetest` runs them and CI does not. What iOS
  is given is tested on the Mac's simulator; its notification center needs a whole app around it.
- An alert before a zman is no use late, and may show whole on a locked phone. Neither is here yet: each comes with the
  zmanim app's alerts, which need it.
