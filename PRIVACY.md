# Privacy policy

Last updated: December 16, 2026

This policy covers the 40seah app for Android (`app.fortyseah`), published by the 40seah project
(<https://github.com/40seah>). The app is free and open source, so everything below can be checked against the code
in this repository.

## In short

- What you enter stays on your phone. The 40seah project runs no server and never receives your data, unless you
  email it a problem report yourself.
- There are no accounts, no sign-in, no ads, no analytics and no automatic crash reporting.
- Two optional features, both off until you turn them on, send data to Google: place lookup by Google, and the
  phone's own backup. Both are described below.

## What the app keeps, and where

The app keeps what you enter (your entries, their dates, times, places and notes, and your settings) in a database
on your phone, in storage that other apps cannot read. Nothing is sent to the 40seah project or to anyone else,
except as described under "What can leave the phone".

## Location

The app works out zmanim for a place. You can type a city or ZIP code, which is looked up in a city list that ships
inside the app and needs no internet. If you tap "Use current location", the app asks Android for your approximate
(city-level) location, while the app is open only. It never asks for precise location or for location in the
background. The location is used on the phone and stored with your entries and settings there.

## What can leave the phone

Each of these is off unless you turn it on.

- **Place lookup by Google.** If you choose Google instead of the built-in city list, the city or ZIP code you
  type, or your approximate coordinates when you use your current location, are sent to Google through Android's
  place lookup so it can name the place. Google handles that request under its own
  [privacy policy](https://policies.google.com/privacy). Nothing else about you or your entries is sent. With the
  built-in list, which is the default, the app does not use the internet at all.
- **Backup.** If you turn on backup, your entries and rule settings are included in Android's own backup to your
  Google account, and only when that backup is end-to-end encrypted with your phone's screen lock. Phones that
  cannot encrypt their backup are not backed up. The 40seah project cannot read these backups.
- **Problem reports.** Under Settings, Advanced, debug mode (meant for testers) keeps a log on the phone of what happens
  in the app, including crashes, and offers to send a problem report. The report holds your entries and their notes
  (deleted entries and earlier versions too), your settings, what the app worked out from them, that log, the app's
  version and the phone's model and system. Each place is replaced by its nearest town or neighborhood, and each entry's
  time is cut to the minute (when it was saved stays exact), unless you choose otherwise. The app does not send it: your
  email app opens with the report attached, addressed to the 40seah project at bugs@40seah.org, and you decide whether
  to send it. Turning debug mode off deletes the log and any report file left on the phone.
- **Export.** You can save your entries to a file locked with a passphrase you choose (AES-256). The file goes
  only where you put it. Without the passphrase it cannot be opened, by us or by anyone.

## Notifications and app lock

Reminders are scheduled on the phone and involve no server. While the phone is locked, a reminder says only
"Reminder". The optional app lock uses the phone's own fingerprint, face or screen lock prompt. The app never sees
your fingerprint or face.

## Sharing and selling

The 40seah project does not collect, share or sell your data. A problem report you choose to email is used only to
look into that problem.

## Keeping and deleting your data

Your data stays on your phone until you delete it. You can delete single entries in the app. Clearing the app's
storage in Android's settings, or uninstalling the app, deletes everything it kept on the phone. A backup in your
Google account is managed, and can be deleted, in your Google account's backup settings. Export files are yours to
keep or delete. A problem report you email is kept only until the problem is looked into, then deleted; to have
yours deleted sooner, reply to it and ask.

## Children

The app is not directed at children and collects no data from anyone.

## Changes

If this policy changes, the new version is published at this address with a new date. The full history of the file
is public in this repository.

## Contact

For a privacy question, write to the developer email shown on the app's Google Play page, or open an issue at
<https://github.com/40seah/40seah/issues>. Please do not put personal details in a public issue.
