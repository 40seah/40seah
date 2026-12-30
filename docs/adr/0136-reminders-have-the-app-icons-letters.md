# 0136. Reminders have the app icon's letters

- Status: Accepted, amended by [0167](0167-a-plain-icon-on-the-phone-and-a-choice-of-seven.md) (a reminder has the icon she has)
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
  With "Hide notification details" on, too, the icon tells whoever knows it which app the reminder is from.
- **Only the letters, not the disc,** since Android draws a notification's icon in one color. It gets the app icon's
  violet: from Android 12 on the phone puts the letters on a disc of it, and before that it draws them in it.
- **The letters and the violet are the launcher's.** `LauncherIconTest` checks both.

## Consequences

- A change to the letters is made in three files: the launcher's foreground, its one-color icon and
  `ic_stat_reminder.xml`.
- The violet is in two: the foreground and `values/colors.xml`.
- The phone makes the violet lighter in dark mode, and a maker's own Android may use another color.
