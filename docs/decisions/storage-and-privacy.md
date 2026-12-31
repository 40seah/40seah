# Storage, backup, app lock and problem reports

What 40seah keeps on the phone, how a copy of it is made, and what never leaves the phone, and why. The last section is
about the Zmanim app. What the user is told is in [PRIVACY.md](../../PRIVACY.md), the form of the export, the report and
what is shared in [FILE-FORMATS.md](../FILE-FORMATS.md), and how code writes to the database in
[store/AGENTS.md](../../store/AGENTS.md) and [data/AGENTS.md](../../data/AGENTS.md). Sharing with a husband's phone has
[its own page](sharing.md).

## Nothing leaves the phone by itself

- **No accounts, no analytics, no crash reporting.** What she records is intimate, and the safest data is data that
  never leaves the phone. Some convenience is given up for it: nobody can get her calendar back for her.
- **Each way out is off until she uses it:** sharing, backup, the export file, a problem report and place lookup by
  Google. PRIVACY.md lists exactly what each one holds, so a new one, or a new field in one, changes that file too.
- **Nothing that shows on a locked phone or in a file's name says what the app is for,** unless the phone itself is set
  to show everything. The export is named `40seah-<date>.40seah`, and the lock's prompt has only the app's name.

## What is stored

- **Only what she entered.** Everything else is worked out again each time, so a corrected rule corrects her whole
  history and no stored result has to be fixed. The one result kept is the day each of her latest entries counted for,
  so that after an update the app can show which ones changed. No newer version could work that out.
- **An entry keeps its exact time, its place and the name of its time zone,** and not an offset from UTC. Its zmanim can
  then be worked out again for where she was.
- **Every change to an entry or a rule adds a record to a log,** in the same transaction. Backup, export and sharing all
  read the log and never copy the database, so there is one form to keep readable for older and newer versions. When
  that form changes, its number goes up, and a phone with an older version says to update first. Without that it would
  drop a field it does not know, and her next edit there would lose it for good.
- **When two copies meet, the newer change of each row wins,** in whatever order they come. A phone's clock can be
  wrong, so changes are ordered by a clock of the app's own (`HybridLogicalClock`), which never goes back.
- **Deleting only marks an entry.** She can bring it back, and an older copy that she restores on that phone does not
  bring it back. So the app cannot yet erase one entry for good, and PRIVACY.md says so. Rows really go only when a
  whole calendar is replaced or removed, and then from the bytes of the file too.
- **What belongs to one phone stays on it:** the app lock, reminders, where she is now, how a page looks. These are
  never in the log, so they are in no backup, export or shared calendar. No file from outside can set one either. Only a
  full report that a tester saves lists them.

## Backup and the export file

- **Android's own backup is used, and only when she turns it on.** The app has no server for it. It runs only where the
  phone encrypts the backup end to end, or copies straight to another phone. Otherwise nothing is backed up, and that is
  meant: Google could read such a backup.
- **Only one file is backed up, the log,** written just before the backup and deleted after it. The backup rules name
  its folder alone, so a new file of the app stays out by itself.
- **The Backup card says when a backup to her account last ran, and warns after a week without one.** Android tells an
  app neither whether the phone's backup is on nor whether a copy arrived, so a quiet week is the only sign there is.
- **There is no "Back up now" in the app,** because Android does not let an app start one. The card opens the phone's
  own backup page.
- **The iPhone app has no backup yet.** iOS would copy the database to iCloud by itself, so its folder is marked to stay
  out. She moves to a new phone with the export file, which also goes between Android and iPhone.
- **The export file is locked with a passphrase she chooses,** of at least 8 characters, by the crypto built into the
  phone. Nobody can open it without the passphrase, and the card says that this means her too.
- **The passphrase is never stored,** not even in what a screen keeps when it is redrawn. On Android the whole app is
  left out of autofill, so no password manager offers to save it and copy it to an account. Compose cannot turn that off
  for one field. A field that should be filled by one, and there is none today, needs this decided again. This is for
  Android. Look at it again for the iPhone when iOS has a supported way.
- **How often the key is stretched is written in each file,** so the number can be raised without breaking old files.
- **A phone that never had an entry takes the file whole,** with its minhag, also over one she just picked in setup: it
  is her calendar moving there. On a phone that ever had one the newer change of each row wins, but a starting minhag
  that nobody picked never replaces what that phone counts by. If the minhag on the phone changed, or is not the one of
  the file, the page names it.
- **A file the app cannot read in full changes nothing,** and one from a newer version says to update first. Restoring
  the same file twice adds nothing.

## App lock

- **It is off at first, and uses the phone's own fingerprint, face or screen lock.** The app has no code of its own to
  forget. Turning it on asks for the lock once, so nobody locks herself out.
- **It locks when the app starts, and after a minute away.** A quick look at something else does not lock it.
- **While it is on, the app is blank in the list of recent apps.** On Android that blocks screenshots too.

## Problem reports

- **She sends a report herself, from her own email app.** It holds her words, the app's version and language, and the
  phone's model and system, and nothing from the calendar. The app makes no connection for it.
- **Everyone gets this page, under About.** Reporting only on GitHub would lose most people, and what is posted there is
  public. GitHub is still offered, with a line that says so.
- **A prompt for an AI app is there to copy, for whoever wants help writing.** The code is public, so an AI can read it
  and say what to look at. The app names no AI, opens none and sends nothing to one. The prompt tells it not to ask for
  names or real dates and not to rule on halacha.
- **A full report is for testers, and only in debug mode.** A wrong calculation cannot be found without the entries, so
  it has them all with their exact times and places: moved ones could turn a case near sunset into another. The page
  says so plainly. She saves it as a file, and sends it to whom she likes.
- **It is in English whatever the app's language,** for whoever reads it. Only the page around it is translated.
- **Debug mode keeps a short log on the phone:** tabs and cards opened, an import, a report that failed, and crashes. It
  is in no backup, and turning debug mode off deletes it. A log that fails turns itself off and never stops the app.
- **On a phone that shows another's calendar** there is no backup or export, and a full report has nothing of hers.

## The Zmanim app

- **It cannot send anything,** as it does not have the permission to use the internet. What it keeps is listed in
  PRIVACY.md. It is in the same kind of database, and stays out of the phone's backup and of what is copied to a new
  phone.
- **It has no lock, export or debug mode, and shares with no other phone.** Share on Today only hands the day's zmanim
  to an app he picks. Report a problem is the same page, with a prompt of its own.

## Where it is in the code

| What | Code | Tests |
|---|---|---|
| The database, the log, the clock | `Store`, `ChangeLog`, `Hlc` | `EntryRepositoryTest`, `HlcTest`, `MigrationTest` |
| What is the phone's own | `PhoneSetting`, `Flag`, `PhoneValue` | `StoredSettingsTest`, `SharedCalendarTest` |
| Restoring, and which change wins | `RecordsFile`, `replay` in `Replay.kt` | `ReplayTest`, `SharedCalendarTest` |
| Rows gone from the file too | `Store.cleanUpOnceCommitted` | `RemovedForGoodTest` |
| Backup | `FortySeahBackupAgent`, `BackupRecord` | `BackupRecordTest` |
| The export file | `ExportFile`, `PhoneCrypto`, `ExportChoices` | `ExportFileTest`, `LockAndExportTest` |
| App lock | `AppModel.locked`, `AndroidLock`, `IosLock` | `LockAndExportTest` |
| No autofill on Android | `FortySeahActivity` | none, so check it by hand |
| Reporting a problem | `ReportPage`, `Report`, `problemSections` | `ReportPageTest`, `ProblemReportTest` |
| Debug mode | `DebugLog` | `DebugLogTest` |
| The Zmanim app sends and copies nothing | its `AndroidManifest.xml` | `PermissionsTest` |
