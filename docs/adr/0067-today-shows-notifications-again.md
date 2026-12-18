# 0067. Today shows the notifications again

- Status: Accepted
- Date: 2026-12-18

## Context

A notification swiped away was gone: nothing in the app showed it again. Before a long Shabbos or Yom Tov in
particular, the one status notification is what she reads to know where things stand, and it is easy to clear by
mistake. The owner asked on 18 December 2026 for a control on Today that shows the app's notifications again, and
chose the shape below the same day: a card from the foot of the screen, not a bubble, holding each notification for as
long as what it is about lasts rather than a fixed number.

## Decision

- **A bell on Today.** A bell at the end of Today's date line opens the notifications card, once there is a place to
  work out times for. The card is worked out when the bell is tapped, not every minute. With every kind of
  notification turned off it says so.
- **The card.** `NotificationsCard` is a `BottomSheet` with a title. Under Next it
  shows the next notification to come; under Sent, those already sent that still matter, latest first. Each is its
  title, with the rest of its text under it.
- **Kept until its subject is over.** Every `Reminder` carries `ends`, when what it is about is over: a hefsek
  reminder its deadline, an onah's its end, a bedikah's that day's sunset (the bedikah after an onah, the next sunset),
  mikvah night's the next dawn, and a Shabbos or Yom Tov status its end at nightfall. `Reminders.schedule` gives a
  `ReminderSchedule`: `ahead`, as before, for the phone to send, and `shown`, sent and not yet over. A hefsek or mikvah
  once recorded and a bedikah once checked off leave both lists, as they always left the schedule. So on Shabbos the
  status stays on the card until havdalah, and over a three-day Yom Tov for all three days.
- **Rebuilt, never stored.** The card is worked out from the entries each time (`recentNotifications`), the same way
  the phone's schedule is. Nothing is read from the phone's notification shade, so no permission is needed, and
  nothing new is stored or backed up.
- **Full words inside the app.** The card uses the full wording even with discreet wording on: only the open,
  unlocked app shows it, and Today already says the status in full. The lock screen and the notifications themselves
  are unchanged.

## Consequences

She can read a notification again from Today after it is swiped away, also on Shabbos and Yom Tov. While a Shabbos or
Yom Tov is under way, the schedule works out the timeline from its eve, so its status can be shown. A notification
turned off in Settings is not on the card either. `RemindersTest` covers how long each kind stays.
