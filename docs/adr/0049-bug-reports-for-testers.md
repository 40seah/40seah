# 0049. Bug reports for testers, saved and sent by the tester

- Status: Accepted, amended by [0095](0095-anyone-can-report-a-problem-by-email.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md)
- Date: 2026-12-16

## Context

The app is going out to testers, and the owner needs to look into what they report, including a calculation they
think is wrong. That cannot be reproduced without their entries and settings. The app has no server, no accounts
and no crash reporting (CONTRIBUTING.md, PRIVACY.md), and the owner ruled out any server for this.

## Decision

- A new shared module, `:diagnostics`, holds debug mode, its log and the report, with no niddah rule or text, like the
  shared modules of ADR 0039. Every app built on this base gets bug reports by adding its own sections.
- Settings ends with an Advanced section: a Debug mode switch, off by default and kept per phone. While it is on, a log
  in the app's own folder, outside any backup, keeps the last 500 lines (up to 1,000 on disk before it is cut back):
  tabs and cards opened, an import, a report that failed, and crashes, each with the moment it was written. Entry and
  setting changes are not logged, as the report's records already hold each with its time. Turning debug mode off
  deletes the log. A crash is noted through the platform's own hook (`Thread.setDefaultUncaughtExceptionHandler`,
  Kotlin/Native's `setUnhandledExceptionHook`), chained to the one before it. A crash's message can hold whatever the
  failing code put in it; the tester can read it before sending. A file
  failure never reaches the app: debug mode then reads as off.
- Report a problem shows only while debug mode is on, where the phone can save a file. Its page says plainly that the
  report holds the person's calendar data with exact places and times and takes their own description. It does not
  show the report: the tester saves the file and can open it before sending.
- The report is one text file (docs/FILE-FORMATS.md): the app version, phone model and system, language, the
  description, every setting, every record (the same records an export holds, so deleted entries and earlier versions of
  each too), what the engine works out at the phone's place (the status and every list in its timeline) from the first
  entry to 60 days ahead, and the log.
- Places and times are exact, as on the phone, so "Worked out" is what the phone showed and a case near sunset can be
  reproduced. Moving them would also need a hook into the records that knows entry types.
- The report's text is in English, whatever the app's language, so that whoever reads it can; the language is named in
  it. Only the page around it is translated.
- The app sends nothing. The report is saved with the platform's own file picker, the one export uses, and the tester
  sends the file however they choose. Nothing stays in the app's own folders: on the iPhone the picker's copy is removed
  once it closes.
- The report names no one, as the app has no accounts; the phone ID in the records is a random one. Notes go as written.

## Consequences

The privacy policy names the report among what can leave the phone, and only by the person's own hand. A report sent
to the project is kept until the root cause of its problem is found, then deleted, or sooner on request. The desktop
app can later load a report's records into an empty store to step through a tester's case.
