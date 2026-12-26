# Privacy policy

Last updated: December 26, 2026

This policy covers the 40seah app for Android and iPhone (`app.fortyseah`), published by the 40seah project
(<https://github.com/40seah>). The app is free and open source, so everything below can be checked against the code
in this repository.

## In short

- The app sends nothing by itself. What you enter stays on your phone unless you choose to share it, back it up, export
  it or send a problem report.
- Sharing your calendar with your husband's phone is optional, and off until you turn it on. If you never use it,
  nothing goes to a sync server. If you do, only your calendar is sent, locked, so that no server can read it. You can
  use our sync server or one of your own.
- There are no accounts, no sign-in, no ads, no analytics and no automatic crash reporting.
- On Android, two optional features, both off until you turn them on, send data to Google: place lookup by Google,
  and the phone's own backup. Both are described below. The iPhone app has neither.

## What the app keeps, and where

The app keeps what you enter (your entries, their dates, times, places and notes, and your settings) in a database
on your phone, in storage that other apps cannot read. It also keeps the day you last opened it, so that it can remind
you to open it before the phone stops your reminders.

While you share, each phone also keeps the key, locked by the phone itself, the server's address and when it last
synced. When sharing ends, the phone deletes the key. It keeps only a locked note that sharing is over, and where on the
server it goes, until it has seen the note there or has tried on 30 days. The address of a sync server of your own stays
until you change it.

Nothing is sent to the 40seah project or to anyone else, except as described under "What can leave the phone".

## Location

The app works out zmanim for a place, because sunset and nightfall depend on where you are. On the first run it
offers to use your approximate (city-level) location, so that your times stay right when you travel. The phone asks
for your permission only after you tap "Allow location". The page where you choose your city offers it again while
location is not allowed.

You never have to allow it. Everything in the app works from a city or ZIP code you type, which is looked up in a city
list that ships inside the app and needs no internet.

If you allow location, the app reads it only while the app is open. It never asks for precise location or for location
in the background. The location is used on the phone, named from the city list inside the app, and stored with your
entries and settings there. If you share your calendar, the place kept with each entry goes with it: the city, and the
approximate position its times were worked out for.

The app also reads the phone's time zone, which needs no permission, and compares it on the phone with the place your
times are for, to ask where you are after you travel.

## What can leave the phone

Every item below is optional. None happens unless you turn it on or do it yourself, and without them the app sends
nothing.

- **Share with partner.** You choose whether to share, and with which phone. The app contacts no sync server until you
  show or scan a code to pair, or set a server of your own. While you share, your calendar as it is now is sent to the
  phone you paired with. That is exactly:

  - your entries, with their dates, times, places, answers and notes,
  - your rule settings, your rav's answers, your vest kavua decisions and the bedikos you keep,
  - when you made and last changed each of these, that the wife made it, and a random number that stands for your phone,
  - the number of the copy, when it was sent, and which version of the rules your app uses.

  Deleted entries, earlier versions of an entry, your current location and your phone's own settings are not sent.

  The other phone sends back a locked receipt. It says which copy that phone has and when it got it, whether both
  calendars match, which version of the rules its app uses, and how often it checks for a new copy.

  Both are end-to-end encrypted. Only the two phones hold the key, which they make when you scan the code. A locked copy
  waits on a sync server, so that the phones need not be on at the same time. Each new copy replaces the last. The
  server deletes a copy about 30 days after it was sent, or sooner if it is full. When you stop sharing, and your phone
  is online, a locked note that says so takes its place, and is deleted the same way.

  You are free to use a sync server of your own instead of ours. Set its address under Share with partner before you
  pair. The server's code is in this repository. Then nothing goes through our server, and the next paragraph, which is
  about ours, does not apply.

  Our sync server runs on Cloudflare. It keeps only these locked files, which neither we nor Cloudflare can open, when
  each was first sent, and, for a day or two after you pair, a public key, which opens nothing. To prevent misuse it
  counts requests, also for each file, for a minute, and new files for a day when it is full, by internet address or by
  group of addresses. Cloudflare records each connection for about a month: the internet address, the time, the size and
  similar technical details. We can see that record too. It does not say whose calendar it is or what is in it.

  The other phone keeps a copy of your calendar. It does not back it up or export it, and leaves it out of a problem
  report. A phone that starts to show another phone's calendar gives up its own, and first offers to save a copy.

  When you stop sharing, once your note is on the server, your calendar is removed the next time that phone connects. If
  that phone does not get the note, it removes the calendar by itself once it has found no recent copy on the server on
  30 days. A phone that never connects again keeps its copy.

  The other phone can stop too. Once it is online, a locked note takes the place of its receipt, and your calendar is
  removed from it. When your phone reads that note, it deletes your calendar's copy on the server and sends no more.
- **Place lookup by Google (Android only).** If you choose Google instead of the built-in city list, the city or ZIP
  code you type is sent to Google through Android's place lookup so it can find the place. Google handles that request
  under its own [privacy policy](https://policies.google.com/privacy). Nothing else about you or your entries is sent,
  and neither is the location the phone finds. With the built-in list, which is the default, looking up a place does
  not use the internet.
- **Backup (Android only).** If you turn on backup, your entries (deleted ones and earlier versions too) and rule
  settings are included in Android's own backup to your Google account, and only when that backup is end-to-end
  encrypted with your phone's screen lock. Phones that cannot encrypt their backup are not backed up. The 40seah project
  cannot read these backups. While backup is on, they also go along when you move to a new phone by cable or
  phone-to-phone transfer. On iPhone, the app keeps its database, with your entries and settings, out of the iCloud
  backup.
- **Problem reports.** Report a problem, under Settings, About, opens your own email app with an email to
  help@40seah.org. It holds what you wrote, the app's version and language, and the phone's model and system, and
  nothing from your calendar. You see all of it, and nothing is sent until you send it. Like any email, it shows us
  your address, which is used only to answer you and is deleted with the report. The page also has a prompt you can copy
  into an AI app of your choice, to help you write the report. It ends with the same version, language, model and
  system. The app sends nothing to any AI; what you paste or type there goes to the company behind it, under that
  company's own privacy policy.
- **Full reports for testers.** Under Settings, Advanced, debug mode (meant for testers) keeps a log on the phone of
  what happens in the app, including crashes. While it is on, Report a problem also offers to save a full report. It
  holds your entries with their exact times and places and their notes (deleted entries and earlier versions too), your
  settings, what the app worked out from them, that log, what you write about the problem, the app's version and
  language, and the phone's model and system. If the phone shares or shows a calendar, the report also says how syncing
  stands. A phone that shows another's calendar leaves that calendar out. The app does not send it: it saves the file
  where you pick, and you decide whether to send it and to whom. Turning debug mode off deletes the log.
- **Export.** You can save your entries (deleted ones and earlier versions too) and rule settings to a file locked with
  a passphrase you choose (AES-256). The file goes only where you put it. Without the passphrase it cannot be
  opened, by us or by anyone. On Android the app does not offer the passphrase to a password manager, so it is not
  synced anywhere unless you copy it there yourself.

## Camera

The app uses the camera only to scan the code when you share your calendar, and asks for permission then. It keeps no
picture.

## Notifications and app lock

Reminders are scheduled on the phone and involve no server. While the phone is locked, a reminder shows only the app's
name and "Reminder", "Shabbat" or "Yom Tov", unless the phone is set to show whole notifications when locked. The
optional app lock uses the phone's own fingerprint, face or screen lock prompt. The app never sees your fingerprint or
face.

## Google Play invites

While the app is invite only on Google Play, an email you send to invite@40seah.org is used only to add the Google
account address you give to the app's tester list in the Google Play Console, so that Google Play lets that account
install the app. That gives the address to Google, which handles it under its own
[privacy policy](https://policies.google.com/privacy). It is not shared with anyone else or used for anything else.

## Sharing and selling

The 40seah project does not sell your data or share it with anyone. If you share your calendar through our sync server,
it holds a locked copy that we cannot read. A problem report you choose to send it is used only to look into that
problem, and an invite request only as described under Google Play invites.

## Keeping and deleting your data

Your data stays on your phone until you delete it. You can delete single entries in the app. Uninstalling the app, or
on Android clearing its storage in the phone's settings, deletes everything it kept on the phone.

If you share your calendar, first stop sharing while your phone is online, and wait until the Share with partner page no
longer says that sharing will end. Then uninstall the app or clear its storage. Otherwise the other phone keeps your
calendar for a month or more. If you uninstall while sharing, an iPhone may keep a key, which no longer opens anything.

A backup in your Google account is managed, and can be deleted, in your Google account's backup settings. Export files
are yours to keep or delete. A problem report you send the 40seah project is kept only until the root cause of the
problem is found, then deleted; to have yours deleted sooner, write to help@40seah.org. An address on the Google Play
tester list stays there until you ask to be removed, by writing to invite@40seah.org, or until the app is open to
everyone on Google Play.

## Changes

If this policy changes, the new version is published at this address with a new date. The full history of the file
is public in this repository.

## Contact

For a privacy question, write to help@40seah.org, or open an issue at <https://github.com/40seah/40seah/issues>.
Please do not put personal details in a public issue.
