# 0136. Reminders have the app icon's letters

- Status: Accepted
- Date: 2026-12-28
- Amends: [0134](0134-the-app-icon-is-forty-in-hebrew.md) and
  [0015](0015-calendar-settings-first-run-and-reminders.md) (the notification icon)

## Context

A reminder on Android had a plain ring, as the app icon once did. Since ADR 0134 the app icon is מ׳, so the ring told
her nothing of whose reminder it was. An iPhone puts the app icon on a reminder by itself. The owner decided on
28 December 2026 that Android's reminders have the same icon.

## Decision

- **A reminder has the letters מ׳** (`ic_stat_reminder.xml`), also on a locked phone. They say no more than the app icon
  does, and the words there stay as ADR 0015 has them.
- **Only the letters, not the disc.** Android draws a notification's icon in one color and puts it on a disc itself.
  `ReminderScheduler.withAppIcon` gives it the app icon's violet for that disc.
- **The letters are the launcher's.** `LauncherIconTest` checks that the file has the same outlines.

## Consequences

- A change to the letters is made in three files: the launcher's foreground, its one-color icon and this one.
- A phone that shows notification icons its own way may use another color.
