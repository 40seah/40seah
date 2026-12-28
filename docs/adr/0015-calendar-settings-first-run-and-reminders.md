# 0015. Calendar, settings cards, first run and the rolling reminder schedule

- Status: Accepted; the preset is Chassidish since [0028](0028-chassidish-preset.md); the city list ships in the app since [0033](0033-city-list-ships-in-the-app.md), amended by [0057](0057-first-run-welcome-and-shorter-setup.md), amended by [0066](0066-common-parlance-for-halachic-terms.md), amended by [0068](0068-tap-a-term-to-see-what-it-means.md), amended by [0091](0091-one-location-and-every-entry-confirmed.md), amended by [0093](0093-reminders-keep-coming-when-the-app-is-not-opened.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md), amended by [0103](0103-the-app-speaks-of-the-seven-days-bedikos-only-when-asked.md), amended by [0136](0136-reminders-have-the-app-icons-letters.md)
- Date: 2026-12-12

## Context

M6 to M8 finish the Android screens and the phone's services: the calendar and day card, the Zmanim tab, one card
per setting, the short first run, and local notifications that never fire on Shabbos or Yom Tov and reveal nothing
on the lock screen.

## Decision

- **Calendar tints come from the engine's timeline**, clipped to each square by actual time (`spanGrid`), so a
  tint starts at the sighting, sunset or nightfall that began it. The day card lists the day's onahs with their
  reasons ("Why"), entries, times and counts; it swipes between days.
- **One card per setting, each editing one settings row.** Rules are listed by `RuleCards`, one per key of
  `SettingsCodec`, and only Custom can change them; a refused value (out of range, or clashing with another rule)
  leaves the rule as it was and says so. Choosing Standard Ashkenazi keeps Custom's stored values for when Custom
  is chosen again.
- **The language card** uses Android 13's per-app language (`LocaleManager`); older phones follow the phone.
- **Places:** the home location is a per-phone row; times use the phone's location when known (the last fix is
  kept on the phone so the app and its reminders open with it), then the home location, then the latest entry's.
  The city list downloads only when the user taps Download, and is checked against the pinned hash. The app's
  only network permission (`INTERNET`) is for that download and opt-in Google lookup.
- **First run:** language (Android 13+), places, home location, past periods, Ready, or "Get the calendar from
  another phone", which pairs instead of asking for past periods (ADR 0051). It shows only on a new
  install with no entries. Past periods are saved as sightings: Day at midday, Night half an hour after nightfall
  on the evening of that date. With "Went" to the mikvah, the latest gets a hefsek before its earliest deadline
  and a mikvah on its mikvah night, so the app starts out permitted.
- **Reminders are a shared, pure schedule** (`Reminders.schedule`): hefsek deadline (exact), onah start, bedikos
  in the seven days, mikvah night, and one status notification before each Shabbos or Yom Tov window ("Permitted
  all Shabbos", "Separated all Shabbos" or "Separated from … to …", plus "Hefsek before candle lighting" when due).
  Nothing is ever scheduled inside a window. The schedule covers 8 days, at most 48 reminders, and is rebuilt when
  the app goes to the background, after each reminder, daily, and after a restart, update, or time, time zone or
  language change.
- **Lock screen:** every notification is private with a public version that says only "Reminder" (or "Shabbos" /
  "Yom Tov" for the status). Discreet wording replaces the unlocked text with the user's own words. The channel is
  named "Reminders" and the icon is a plain ring.
- **Exact alarms** only for the hefsek deadline (`USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM` before Android 13);
  everything else uses a ten-minute window.

## Consequences

- The iPhone app reuses the schedule and its texts; only the alarm and notification calls are per platform.
- Notification preferences are one JSON row, per phone, never backed up or synced.
