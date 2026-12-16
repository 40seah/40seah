# 0049. Bug reports for testers, emailed by the tester

- Status: Accepted
- Date: 2026-12-16

## Context

The app is going out to testers, and the owner needs to look into what they report, including a calculation they
think is wrong. That cannot be reproduced without their entries and settings. The app has no server, no accounts
and no crash reporting (CONTRIBUTING.md, PRIVACY.md), and the owner ruled out any server for this.

## Decision

- A new shared module, `:diagnostics`, holds debug mode, its log and the report, with no niddah rule or text, like
  the shared modules of ADR 0039. Every app built on this base gets bug reports by adding its own sections.
- Settings ends with an Advanced section: a Debug mode switch, off by default and kept per phone. While it is on, a log
  in the app's own folder, outside any backup, keeps the last 500 lines (up to 1,000 on disk before it is cut back) of
  tabs, cards, settings and rules changed, entries saved by type and ID, the status run's time and crashes, each line
  with the moment it was written. It never holds a place or an entry's own time. Turning it off deletes the log. A crash
  is noted through the platform's own hook (`Thread.setDefaultUncaughtExceptionHandler`, Kotlin/Native's
  `setUnhandledExceptionHook`), chained to the one before it. A crash's message can hold whatever the failing code put
  in it; the tester sees it before sending.
- Report a problem shows only while debug mode is on. Its page says plainly that the report holds the person's
  calendar data, takes their own description, and can show the whole report before it goes.
- The report is one text file (docs/FILE-FORMATS.md): the app version, phone model and system, language, the
  description, every setting, every record (the same records an export holds, so deleted entries and earlier versions of
  each too), what the engine works out (status, periods, onahs with their reasons, cycles, flags, kavuos) from the first
  entry to 60 days ahead, and the log.
- Unless the report's "Include exact places and times" switch is on, each place goes to its nearest town or neighborhood
  in the bundled list (`PlaceIndex.townNear`), and each entry's own time is cut to the minute, before anything is
  written or worked out. The results then carry no sunset of the exact place and match the records; an entry's time
  taken from the place's sunset could otherwise give the place away. When a record was saved (its version stamp) stays
  exact: it comes from the clock, not the place, and replaying the records needs its order. That switch is off by
  default and meant for a case near sunset.
- The report's text is in English, whatever the app's language, so that whoever reads it can; the language is named
  in it. Only the page around it is translated.
- The app sends nothing. It opens the phone's email app addressed to bugs@40seah.org, with the description and the
  basics in the body and the file attached through a FileProvider; the tester sends it or not. Only email apps are
  offered. The file is deleted at the next report or when debug mode is turned off, never at launch, as the email app
  may still be reading it; it sits in the cache, which the phone may clear. On the iPhone the Report row waits for an
  email step of its own; debug mode and the log already work.
- The report names no one, as the app has no accounts; the phone ID in the records is a random one. Notes go as
  written, and the email shows the sender's address, which a tester can avoid by sending from another address.

## Consequences

The privacy policy names the report among what can leave the phone, and only by the person's own hand. The desktop
app can later load a report's records into an empty store to step through a tester's case.
