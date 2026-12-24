# Privacy policy

Last updated: December 24, 2026

This policy covers the 40seah app for Android and iPhone (`app.fortyseah`), published by the 40seah project
(<https://github.com/40seah>). The app is free and open source, so everything below can be checked against the code
in this repository.

## In short

- What you enter stays on your phone. The 40seah project runs no server and never receives your data, unless you
  send it a problem report or a Google Play invite request yourself.
- There are no accounts, no sign-in, no ads, no analytics and no automatic crash reporting.
- On Android, two optional features, both off until you turn them on, send data to Google: place lookup by Google,
  and the phone's own backup. Both are described below. The iPhone app has neither.

## What the app keeps, and where

The app keeps what you enter (your entries, their dates, times, places and notes, and your settings) in a database
on your phone, in storage that other apps cannot read. It also keeps the day you last opened it, so that it can remind
you to open it before the phone stops your reminders. Nothing is sent to the 40seah project or to anyone else,
except as described under "What can leave the phone".

## Location

The app works out zmanim for a place, because sunset and nightfall depend on where you are. On the first run it
offers to use your approximate (city-level) location, so that your times stay right when you travel. The phone asks
for your permission only after you tap "Allow location". The page where you choose your city offers it again while
location is not allowed.

You never have to allow it. Everything in the app works from a city or ZIP code you type, which is looked up in a city
list that ships inside the app and needs no internet.

If you allow location, the app reads it only while the app is open. It never asks for precise location or for location in
the background. The location is used on the phone, named from the city list inside the app, and stored with your entries
and settings there.

The app also reads the phone's time zone, which needs no permission, and compares it on the phone with the place your
times are for, to ask where you are after you travel.

## What can leave the phone

None of these happens unless you turn it on or do it yourself.

- **Place lookup by Google (Android only).** If you choose Google instead of the built-in city list, the city or ZIP
  code you type is sent to Google through Android's place lookup so it can find the place. Google handles that request
  under its own [privacy policy](https://policies.google.com/privacy). Nothing else about you or your entries is sent,
  and neither is the location the phone finds. With the built-in list, which is the default, the app does not use the
  internet at all.
- **Backup (Android only).** If you turn on backup, your entries and rule settings are included in Android's own
  backup to your Google account, and only when that backup is end-to-end encrypted with your phone's screen lock.
  Phones that cannot encrypt their backup are not backed up. The 40seah project cannot read these backups. On
  iPhone, the app keeps its database, with your entries and settings, out of the iCloud backup.
- **Problem reports.** Report a problem, under Settings, About, opens your own email app with an email to
  help@40seah.org. It holds what you wrote, the app's version and language, and the phone's model and system, and
  nothing from your calendar. You see all of it, and nothing is sent until you send it. Like any email, it shows us
  your address, which is used only to answer you and is deleted with the report. The page also has a prompt you can copy
  into an AI app of your choice, to help you write the report. It ends with the same version, language, model and
  system. The app sends nothing to any AI; what you paste or type there goes to the company behind it, under that
  company's own privacy policy.
- **Full reports for testers.** Under Settings, Advanced, debug mode (meant for testers) keeps a log on the phone of what
  happens in the app, including crashes. While it is on, Report a problem also offers to save a full report. It holds
  your entries with their exact times and places and their notes (deleted entries and earlier versions too), your
  settings, what the app worked out from them, that log, what you write about the problem, the app's version and
  language, and the phone's model and system. The app does not send it: it saves the file where you pick, and you decide
  whether to send it and to whom. Turning debug mode off deletes the log.
- **Export.** You can save your entries to a file locked with a passphrase you choose (AES-256). The file goes
  only where you put it. Without the passphrase it cannot be opened, by us or by anyone. On Android the app does not
  offer the passphrase to a password manager, so it is not synced anywhere unless you copy it there yourself.

## Notifications and app lock

Reminders are scheduled on the phone and involve no server. While the phone is locked, a reminder says only
"Reminder". The optional app lock uses the phone's own fingerprint, face or screen lock prompt. The app never sees
your fingerprint or face.

## Google Play invites

While the app is invite only on Google Play, an email you send to invite@40seah.org is used only to add the Google
account address you give to the app's tester list in the Google Play Console, so that Google Play lets that account
install the app. That gives the address to Google, which handles it under its own
[privacy policy](https://policies.google.com/privacy). It is not shared with anyone else or used for anything else.

## Sharing and selling

The 40seah project does not collect, share or sell your data. A problem report you choose to send it is used only to
look into that problem, and an invite request only as described under Google Play invites.

## Keeping and deleting your data

Your data stays on your phone until you delete it. You can delete single entries in the app. Uninstalling the app,
or on Android clearing its storage in the phone's settings, deletes everything it kept on the phone. A backup in your
Google account is managed, and can be deleted, in your Google account's backup settings. Export files are yours to
keep or delete. A problem report you send the 40seah project is kept only until the root cause of the problem is
found, then deleted; to have yours deleted sooner, write to help@40seah.org. An address on the Google Play tester list
stays there until you ask to be removed, by writing to invite@40seah.org, or until the app is open to everyone on Google
Play.

## Children

The app is not directed at children and collects no data from anyone.

## Changes

If this policy changes, the new version is published at this address with a new date. The full history of the file
is public in this repository.

## Contact

For a privacy question, write to help@40seah.org, or open an issue at <https://github.com/40seah/40seah/issues>.
Please do not put personal details in a public issue.
