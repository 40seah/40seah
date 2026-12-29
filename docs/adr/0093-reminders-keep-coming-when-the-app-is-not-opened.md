# 0093. Reminders keep coming when the app is not opened

- Status: Accepted; amended by [0100](0100-setup-asks-the-minhag-and-shows-how-far-along-it-is.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md), amended by [0120](0120-a-mikvah-may-be-entered-before-its-night.md), amended by [0124](0124-an-update-says-which-entries-count-for-another-day.md), amended by [0148](0148-alerts-before-a-zman.md)
- Date: 2026-12-24
- Amends: [0015](0015-calendar-settings-first-run-and-reminders.md), [0040](0040-iphone-platform.md),
  [0057](0057-first-run-welcome-and-shorter-setup.md) and [0091](0091-one-location-and-every-entry-confirmed.md)

## Context

An iPhone wakes the app for nothing, so its reminders ended eight days after the app was last open. Android rolls them
forward daily, but pauses an app left unused for about 90 days, which clears its alarms, and Samsung puts one to sleep
after 16 days. Nothing told her that they had stopped. Hefsek reminders went out on three days only, then waited for the
app to be opened. The owner asked on 24 December 2026 that reminders reach someone who does not open the app for weeks,
and decided what follows, except where it says it was settled while building.

## Decision

- **Sixty days on an iPhone.** `ReminderSpan` says how far ahead each phone is given its reminders. An iPhone sets 60
  days ahead, at most 58, since it keeps 64 and the other six ask her to open the app. Android keeps its 8 days,
  rolled daily.
- **A hefsek is reminded every day until one is recorded,** on both phones, but never on Shabbat or Yom Tov. The owner
  accepted this for the beta and may look at it again after.
- **A reminder to open the app.** `BackupReminders` says why a phone may stop the others, and how many days after the
  app was last open to say "Open the app to keep reminders coming": 13 and 15 on a Samsung, 60 and 75 where Android
  may pause the app, and 56 and then every 30 on an iPhone. It comes at 11:00 by the phone's clock, or on the weekday
  before a Shabbat or Yom Tov (`Snapshot.weekdayBy`), and says only "Reminder" on a locked phone. A phone that will
  not stop them gets none, nor does one with every kind off. `last-opened` keeps when the app was last on screen, on
  this phone only.
- **A Reminders page ends the first run.** It asks to allow reminders, then for what else the phone needs: on Android,
  not to pause the app; on a Samsung, to add it to the phone's "Never sleeping apps". The app cannot read Samsung's
  list, so she says when it is done. The page can be left for later, and the same lines head the Notifications card.
- **Questions are numbered.** Each `SetupStep` has a number, and `asked` keeps the highest one this phone was asked.
  After an update, once What's new is closed and nothing else waits for her, `AppModel.askNew` asks the higher ones
  that apply. A new question, or an old one needing a new answer, takes the next number. A phone set up before is
  asked the Reminders page only if reminders come to it now and Android may pause the app; a phone restored from a
  backup always.
- **Today says when reminders are off.** Where the phone let them come and no longer does, Today's offer card says so
  and opens where to allow them. After Not now it says nothing until they have come again. `Offer` holds what the card
  says.
- **The phone's notification settings link to the app's.** Android's "Additional settings in the app" and the iPhone's
  link both open the Notifications card.
- **A reminder with a time names its city,** after the time: "Mikvah night · after 5:17 PM - Brooklyn, NY". The locked
  text, hidden details and Today's notifications card name none. Today itself names a city only on "Change location",
  with location off: open, the app knows where she is. The owner decided this on 22 December 2026.
- **The status before Shabbat stays as it is,** though without new entries it can say "Permitted" when she is not.

Settled while building, not by the owner:

- **A move found while a question is on screen** is told once it is answered, rather than lost.
- **There is one app window on Android.** The link in the phone's settings opens an activity with no window,
  `NotificationSettingsLink`, which brings the app to the front as its icon does, and so does a tapped reminder.
  `singleTask` would keep one window too, but coming back by the icon then closes an open file picker, and an export
  is lost.
- **A reminder that comes too late shows nothing.** A sleeping Android phone can hold one that is not exact for hours,
  even into Shabbat. `AppModel.mayRemind` drops one when what it is about is over, and any on Shabbat or Yom Tov.

## Consequences

No permission is added, and nothing leaves the phone. To add a question, add a `SetupStep` with the next number, say
whom it is for in `applies`, and give it a page in `FirstRun`.

`SetupQuestionsTest` holds the questions and the offer; `RemindersTest` the days, the limit and the reminders to open
the app; `ScheduledRemindersTest` their words and cities; `TabsScreenshotTest` the page.

### Known limits

- After a trip, reminders still go by the old city until the app is opened, on both phones (ADR 0091). They now name
  it.
- Reminders set far ahead say what was true when the app was last open.
- Samsung's times and the action that opens its list are not documented by Samsung for apps. Where the list does not
  open, the app's page in the phone's Settings does.
- An iPhone that allowed notifications before this is asked again for the link, without a prompt. No source says that
  iOS then shows it.