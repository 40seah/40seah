# 0102. Her calendar on his phone, read only

- Status: Accepted, amended by [0104](0104-her-answer-ends-with-his-code.md), amended by [0107](0107-places-and-storage-in-modules-of-their-own.md),
  amended by [0120](0120-a-mikvah-may-be-entered-before-its-night.md), amended by
  [0152](0152-the-app-sets-every-vest-kavua-by-itself.md)
- Date: 2026-12-25
- Supersedes: [0051](0051-partner-sharing.md)
- Amends: [0005](0005-privacy-no-accounts.md), [0012](0012-storage-and-change-log.md),
  [0015](0015-calendar-settings-first-run-and-reminders.md), [0016](0016-backup-export-and-app-lock.md),
  [0040](0040-iphone-platform.md), [0049](0049-bug-reports-for-testers.md),
  [0056](0056-iphone-signing-devices-and-versions-in-project-yml.md),
  [0057](0057-first-run-welcome-and-shorter-setup.md),
  [0082](0082-the-open-cycle-follows-where-she-is-now.md),
  [0091](0091-one-location-and-every-entry-confirmed.md),
  [0093](0093-reminders-keep-coming-when-the-app-is-not-opened.md),
  [0100](0100-setup-asks-the-minhag-and-shows-how-far-along-it-is.md),
  [0101](0101-a-tour-plays-the-app-itself-once-on-every-phone.md)

## Context

ADR 0051 planned sharing between two phones that both write. It was never built. Two writers need her city as it is
now, questions about whose rules win, and windows for cases that hardly ever happen. The owner wants none of these,
and wants small running costs, since the project is paid for by its community. On 22 December 2026 the owner decided
that his phone shows her calendar and changes nothing, and approved the design below. It has to stay possible for both
to write later, but no logic for that is built now.

Three ways were weighed:

- **One sealed file on a relay, replaced whole each time.** Chosen. Nothing has to be numbered, put in order or
  merged, and a sync that was missed is made good by the next. The whole calendar travels each time, about 64 KB for
  five years.
- **A queue of small messages,** each deleted once it is read, as in ADR 0051. Only two writers need it. With one, it
  adds messages that are lost, late or out of order, and still needs a full copy at the start and after a gap.
- **Directly between the phones on one Wi-Fi.** Nothing is stored anywhere, but both apps have to be open in the same
  place, so his phone would be out of date most of the time.

## Decision

It is her sharing her own calendar, and every text says it so. Decided by the owner on 22 December 2026 unless another
date is given.

- **What is sent.** Everything in the calendar as it is now, her notes included, with nothing to pick:
  `currentCalendar` is every entry that is not deleted, the rules, her rav's answers, vest kavua decisions, the
  bedikos she keeps and the calendar's times. Deleted entries, earlier versions, the phone's own settings and where
  she is now are never sent (`SharingTest.nothingButTheCalendarIsSent`). An entry goes with its place as it was saved,
  and with location on that is an approximate position under the city's name: the middle of the city could move a
  sunset by a minute or two, and an entry with it to another day.
- **Pairing, in person.** His phone shows a QR code that holds a one-time public key and the relay's address. She
  reads what he will see and agrees; then her phone scans it (`PairPhones.kt`, `ShareCode`). No digits are typed: the
  code is only ever on his screen, and the relay takes one answer to it. Whoever answers first with a photo of it can
  show him a false calendar, and her phone then says so, but nobody can open hers.
- **The seal.** P-256 key agreement, HKDF and AES-256-GCM, all from the phone itself, bound to the box's name
  (`ShareKeys`, `SealedFile`, docs/FILE-FORMATS.md). The root key is kept in the database only sealed by the phone's
  key store (`KeyLock`), so a copied database opens nothing. ADR 0056 said that the iPhone's only encryption is the
  export file's, and this is a second use. Its answer about encryption still holds, since the app brings none of its
  own; it is to be checked again with the store rules before release.
- **The relay** is ADR 0098's: our own at `sync.42seah.org`, or one's own, whose code is in `relay/`. The phones do
  not sync over Wi-Fi, and no push is sent.
- **Syncing.** Her phone sends a minute after a change and as the app is left. His asks when the app is opened and
  about every four hours; only with one's own relay can he choose how often. Each file takes the place of the whole
  calendar on his phone, in one transaction (`replaceCalendar`), so a file that is cut, changed, older or not readable
  changes nothing.
- **"Both phones match"** means a checksum. His phone sends a sealed receipt with a checksum of what it really holds,
  over the text as it came, so an older app that does not know a new field still matches
  (`aFieldHisAppDoesNotKnowStillMatches`). Two versions can work out different answers from the same entries, so each
  file and receipt also carries `Engine.RULES_NUMBER`. When the two differ, both phones ask for an update in place of
  saying that they match. `RulesNumberTest` fails when an answer changes and the number does not.
- **One icon beside Today's bell,** only while sharing, with a red dot when this phone has a problem; the Sharing page
  says which (`Sharing.status`, `SharingStatusTest`). A missing file shows it only after a day, or when a check then
  fails (24 December 2026, ADR 0098). Nothing else on Today speaks of syncing, and it posts no notification. The
  page gives the time of the last try, and his says when it found no new changes, so that one sees that it happened
  (the owner, 26 December 2026).
- **His phone has her screens.** The owner decided on 25 December 2026 against screens of its own for him. The store
  refuses every change while `LocalStore.canEdit` is false, and a tap that would make one opens a window: "For now,
  entries are made on her phone", and from both phones in a later version. Every tap that writes asks `mayEdit` in
  `AppModel` first. What is not a tap, such as an imported file, the store itself refuses
  (`ShowingTest.nothingOnHisPhoneWrites`). Backup, export, import and Recently deleted are not offered there, and a full
  report holds nothing of hers.
- **His times are for her city:** the city of her latest entry that is not ahead of now. His own city is for his
  Zmanim tab alone, and he is asked for his location for nothing else. This replaces ADR 0082's "where she is", which
  would need her location.
- **His reminders** are the onah, mikvah night and the status before Shabbat, all off until he turns them on. They go
  by her city, and none rings on Shabbat or Yom Tov there. **One can ring on his own Shabbat or Yom Tov,** when it
  does not begin and end in both cities at about the same time, or when one of them keeps a second day and the other
  does not. This is a known exception to ADR 0015. The owner decided that preventing it is not worth the complexity
  for now.
- **Stopping removes her calendar from his phone,** from the bytes of the file too (`removeCalendar`,
  `RemovedForGoodTest`). Either of them can stop. A sealed note takes the file's place on the relay. Its form never
  changes, so a phone with an old version still understands it. A phone that lost its key can stop too. If the note is
  lost, his phone removes the calendar by itself after 30 days on which it found no file (24 December 2026).
- **Setup.** Welcome has a second button, "Get the calendar from another phone", as ADR 0051 had it. It leads through
  the language and his city to the code (`SetupStep.CODE`), with neither the minhag nor reminders. A phone that shows
  another's calendar is asked no question of setup. It is asked to allow notifications when he turns on the first
  reminder.

Settled while building, not by the owner:

- **The tour on his phone** (25 December 2026) has no page on recording, and never opens there by itself.
- **Her phone wakes once a day** to ask whether the relay still has the file, and sends it once a week with no change,
  so that it does not run out after 30 days.
- **Every answer of the relay is marked** `Sync-Relay: 1`, so a sign-in page of a public Wi-Fi is never taken for it.
- **A note is looked at once more,** an hour or more after the relay took it. A file whose sending was given up can
  still land over it, and then the other phone would show or say that nothing had stopped. If anything but the note is
  there, or nothing, the note is written again (`StoppingTest.aFileThatLandsOverHerNoteIsReplacedByIt`).
- **An old file counts as none.** A relay that goes on giving the last file would hide that she stopped. Hers sends one
  a week and a relay deletes each after 30 days, so one that he has already and that was sent over 31 days ago counts
  as a day without a file (`SharingTest.aRelayThatHidesThatSheStoppedIsFoundOut`). A file that his phone cannot read
  neither adds a day nor starts them again.
- **A false calendar cannot break his phone.** Records with a time outside fixed years, from 1899 to 2199, are refused
  (`TIMES`), and so is a file that opens to over 16 MiB. A full calendar opens to about 4 MiB. None sets a setting of
  the phone, such as the app lock, or moves its clock so far that its own backup would be refused, and neither does an
  imported file (`SharedCalendarTest`).
- **A lost key is tried again at every sync,** since a phone's key store can fail for a while. Only a new pairing
  makes a new key.
- **A full report has a section "Sharing":** how syncing stands, with file numbers, times and the kind of the last
  failure. No key, box name or address is in it, nor in the log (`SharingTest.aReportHoldsNoSecret`).

### Permissions, background work and libraries

- **The camera** (`CAMERA`; `NSCameraUsageDescription` on an iPhone) reads the code on his phone. It is asked for when
  she taps "Agree and scan his code", and no picture is kept. It is marked as not required, or Google Play would hide
  the app from phones without one, his included. When it is refused, the page says how to allow it: ADR 0051's photo
  through the phone's camera app is not built, since a picture could be of a code that someone sent her.
- **Background work.** On Android `SyncJob` runs in the phone's own `JobScheduler`. A job that waits for a connection
  needs `ACCESS_NETWORK_STATE`, which Android grants without asking and which shows only whether there is one. An
  iPhone has a background refresh (`IosSync`), which iOS runs when it sees fit, and about half a minute to finish as
  the app is left.
- **Libraries, on Android alone.** CameraX runs the camera, and ZXing's core draws and reads the code, since Android
  has no reader or writer of its own and its own camera interface takes far more code. Both are under Apache-2.0, and
  `camera-core` is also under BSD-3-Clause; the license check allowed both already. `androidx.test:runner`, under
  Apache-2.0, runs one test on the emulator and never ships. An iPhone reads and draws a code by itself.

### Kept ready for two phones that write

Four things, with no logic behind them: keys and a box for the other direction, since the receipt already has its own;
the clock value and phone id of each entry, which are sent as they are; one question, `canEdit`, in one place; and
unknown fields, which a phone ignores and keeps.

## Consequences

- Something of the calendar can now pass through a server of ours, sealed, but only once she shares. PRIVACY.md says
  what it keeps and what Cloudflare records.
- The tests run two phones over a relay in memory (`Couple`): `PairingTest`, `SharingTest`, `StoppingTest`, and
  `SharingHistoriesTest`, where anything goes wrong at any step. `RealRelayTest` runs them over the relay itself.
- Before release, two Android phones and the iPhone simulator are tried by hand. The owner has no iPhone, so testers
  try real ones after it.

### Known limits

- His Today and reminders can say "Permitted" from an old copy when she is not. The dot tells of a check that failed,
  not of what she has not entered yet.
- If she travels and enters nothing, his times are for the old city.
- An iPhone that is closed may update hours late, and her dot can stay on for that alone.
- Her phone needs a camera.
- If his phone does not get her note, her calendar stays on it, marked as old, until it has found no file on 30 days.
  If her phone was only broken or off for that long, the same removes it, and she shares again.
- If the relay gives his phone a file that it cannot read after she stopped, her calendar stays there, with the dot and
  "Update the app on this phone". It looks like a file of a newer app of hers.
- A file whose sending her phone gave up can still land over her note after it looked for the note again, an hour or
  more later. If his phone had not read the note by then, her calendar stays on it for about 60 days more.
- If a clock is wrong by over a month, his phone can say that the calendar may be old though it has the last file. It
  does not remove it as long as new files come.
- If his phone lost its key, it cannot see that new files come. It removes the calendar about 60 days after the last
  one it read, and says that sharing was stopped on the other phone.
- If the relay forgets his note before her phone looks, hers can say that both match until it sends the next weekly
  file. The dot comes a day after that, at most about nine days after he stopped.
- When the relay forgets a new file he had not fetched, his phone can go up to a day without a dot.
- A calendar over 256 KiB, about 20 years of entries, cannot be shared. If hers grows past it, nothing new is sent,
  and his phone removes the old copy about 60 days later.
- An internet filter has to allow `sync.42seah.org`.
- The relay can be down, or forget files before their time (ADR 0098).
- Sharing does not come along to a new phone of hers. She shares again.
