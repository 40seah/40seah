# 0016. Backup, encrypted export and app lock

- Status: Accepted (parts changed by ADR 0025), amended by [0058](0058-no-autofill-so-password-managers-never-get-the-export-passphrase.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md), amended by [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md)
- Date: 2026-12-12

## Context

M9 makes the data safe to lose a phone over and safe to hand a phone to someone: an opt-in system backup, an
export file the user keeps, and an opt-in app lock. The spec rules out accounts, sign-in and any server that can
read her data (ADR 0051).

## Decision

- **What leaves the phone is the change log, never the database.** `RecordsFile` writes every entry and shared
  setting change as one JSON document with its sync format version; restoring replays it, so the newer change
  wins, restoring twice changes nothing, and an older app refuses a newer file. Per-phone settings (notifications,
  discreet wording, app lock, last place) are not in the change log, so they never leave the phone.
- **Android Auto Backup, opt-in.** A custom `BackupAgent` writes `files/backup/records.json` just before a full
  backup and deletes it after. The backup rules include only that folder, and only when the transport says the
  backup is end-to-end encrypted (Android 9+, with a screen lock) or is a phone-to-phone transfer. Otherwise
  nothing is backed up. After a restore, the file is replayed into the new phone's database.
- **The Backup card shows the last backup run, and warns after a quiet week.** Android does not tell an app whether
  the phone's own backup is on, or whether an upload succeeded. The agent keeps, in preferences outside the backup,
  the time of the last run to the user's account (put back if the run is over quota) and when backup was turned
  on. The card shows that date, and a note when a week passes with neither, which is the only sign the phone gives
  that its backup is off.
- **The export uses the phone's own crypto: AES-256-GCM, with a key from PBKDF2-HMAC-SHA256.** Both are standard
  (NIST SP 800-38D, RFC 8018) and built into Android (`javax.crypto`) and iOS (CryptoKit, CommonCrypto), so the
  app ships no crypto library. The defaults are 600,000 iterations (OWASP's figure), a 16-byte random salt and a
  12-byte random nonce. The header (magic, format version, algorithm, iterations, salt, nonce) is the associated
  data, so changing any of it fails the tag. A file asking for over 10 million iterations is refused. PBKDF2 is
  run over HMAC-SHA256 on the UTF-8 bytes of the passphrase in Unicode NFC, not through `PBEKeySpec`, whose
  character encoding differs between providers; it is tested against the RFC 7914 vectors and the JVM's own.
  A wrong passphrase or a changed file fails the tag and says so. Passphrases are never stored or kept in saved
  screen state. Export on iPhone comes with the iOS app.
- **Files go through the phone's own picker** (Storage Access Framework), so the app needs no storage permission
  and sees only the file the user picks. The suggested name is `40seah-<date>.40seah`, which says nothing about
  what the app is for.
- **App lock** asks for the fingerprint, face or screen lock (`BiometricPrompt` with the screen lock allowed;
  Android 8 and 9 use the screen lock's own page). It is off by default, can be turned on only after one successful
  unlock, and locks again after a minute away (`AppModel.LOCK_GRACE`) or on a cold start. While it is on, the
  window is `FLAG_SECURE`, so the app is blank in the recent apps list and in screenshots. The prompt's title is
  the launcher name only.

## Consequences

- An app cannot start a backup or let it run over mobile data: `BackupManager.requestBackup` is a system API, and
  the network is the phone's own setting. While backup is on, the card opens the phone's backup screen
  (`com.android.settings.BACKUP_SETTINGS`, or Settings where a phone lacks it); Google's backup there offers Back up
  now and a switch for mobile data.
- Phones without Google services, and moves between Android and iPhone, use the export file.
- A forgotten export passphrase cannot be recovered; the card says so.
- Raising the iteration count later needs no format change: the count is in each file's header.
