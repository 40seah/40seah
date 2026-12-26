# 0051. Partner sharing: one scan, typed digits, and a relay that cannot read

- Status: Superseded by [0102](0102-her-calendar-on-his-phone-read-only.md), amended by [0098](0098-the-sync-relay-forgets-its-oldest-box.md)
- Date: 2026-12-16

## Context

A wife and husband each have the app, and what one enters should appear on the other's phone with nothing to do,
like a shared calendar, with no accounts or passwords. The owner decided the frame: pairing once, in person, by
QR code (ADR 0005); a relay that works like a queue, holds only sealed bytes, deletes a message once it is collected
and lets anything uncollected expire after 7 days; offline changes wait on the phone; the later edit wins, as in
the change log (ADR 0012); entries and the halachic rules are shared and per-phone settings stay on each phone. The
owner runs no server of their own. This record settles pairing, the first sync and the relay. The design was argued
through by two reviewers, and the owner chose the hosting plan, the relay's licence and the scanner.

## Decision

### What is shared

- Entries, kavua decisions (`kavua.*`), the halachic rules (`SettingsCodec.names`) and the calendar's times
  (`zman.nightfall`, `zman.candle-lighting`). Everything else, including the Zmanim page's shitos and the phone's
  role, stays on the phone (`SettingsRepository.scopeOf`).
- Two phones of the same role may share (her phone and her tablet).

### Pairing: one scan and three typed digits

- **Either phone shows a code, and the other scans it.** The Sharing page offers "Show a code" and "Scan a code"
  side by side.
- **The code holds no secret.** It is base64url text, without padding (`kotlin.io.encoding.Base64`), of
  `u8 version | 65-byte P-256 public key (X9.63) | u8 length | relay URL`. With the default URL that is about
  90 bytes, a version 7 code at error correction M. It is not a link, so a camera app does not offer to open it.
- **Keys.** Each phone makes a one-time P-256 key pair; the scanning phone (K) derives the shared secret by ECDH
  from the shown key. HKDF (RFC 5869) over the platform's HMAC-SHA256, tested against the RFC's vectors, gives four
  keys: one to seal and one to name messages, for each direction. `javax.crypto` has no HKDF at Android 8, so its
  two HMAC steps are written out. The one-time private keys are erased after pairing. The kept keys live in the
  Android Keystore and the iOS Keychain with `AfterFirstUnlockThisDeviceOnly`, so they never enter a backup.
- **Hello.** K writes its public key and a sealed hello once to `/h/{SHA-256("hello" || shown key)}`, a path that
  accepts one write and then reads only. The phone that showed the code (J) reads it, derives the same keys and
  sends a sealed confirm.
- **Digits.** Only after K has opened J's confirm does K show three digits taken from the shared key. J goes on only
  when they are typed into J, with three tries and then a new code. Before the digits match, nothing has crossed
  but the hello and a confirm with no content.
- **What a photo of the code can do.** After pairing, nothing. While the code is on screen, someone who answers
  first makes K's write fail ("Someone else answered this code"); someone who answers later cannot replace K's
  hello. Either way they get no data, and a random guess at the digits passes about 3 times in 1,000.
- **What the relay can do.** It cannot read, change, reorder or replay a message, or stand in the middle of
  pairing: it never sees the shown key. It can delay or drop messages (the app shows "last heard") and it sees
  addresses, times and sizes.

### The first sync: the content decides, the couple chooses only when it matters

- **Exchange.** Each phone sends a sealed summary (sync format and app version, role, device id, highest clock
  value, entry count, first and last entry date, and its effective rules with whether they were ever changed), then
  a snapshot of its entries and kavua rows in chunks of at most 256 KiB. Nothing is applied until all of it has
  arrived. A different sync format stops pairing before any data moves.
- **Decide.** Both phones work out the same picture.
  - One phone has no entries: its calendar takes the other's, with no question.
  - Both have entries: "Keep both" or "Keep only [that phone's]", with the smaller side listed and "Save a copy
    first". "Keep both" is preselected when the two share entries, as when a couple pairs again.
  - The rules differ in effect: both are shown as whole sets, and a set someone chose is preselected over one
    never changed. When both were chosen, neither is preselected.
  - The choice is made on the wife's phone when the roles differ, otherwise on the scanning phone, and both
    phones show it.
- **Apply,** in one transaction on each phone. "Keep both" replays the other phone's snapshot (last writer wins;
  entry ids are random UUIDs, so two histories never collide). "Keep only" removes the other side's unshared rows
  without logging them, after offering an export. The phone's push mark then moves to the end of its log.
- **The rule set is written as one decision.** The deciding phone moves its clock past the other's and writes the
  chosen rule set as a switch stamp, at every pairing. Rules never merge row by row across two histories.

### A change of minhag is one record

- A switch (choosing a preset, starting Custom from a base, a times change that turns a preset into Custom, and the
  pairing choice) writes every rule and calendar-time key under one clock value. Under a named preset, Custom's
  stored rules are written again as they are, so they still wait for her. Under Custom, the values are written,
  with an empty row where a rule equals its base, so a correction to the base reaches her.
- Editing one rule under Custom writes that one row, so two edits of different rules on the two phones both stay.

### Ongoing sync

- **Outbox.** Every change-log row after the push mark whose device id is not the partner's. An import or a restore
  on a paired phone therefore reaches the other phone; a row that comes back logs nothing (`INSERT OR IGNORE`) and
  stops.
- **Names.** Message `n` in direction `d` has the capability `HMAC(name key d, n)`, and the relay stores it under
  `SHA-256(capability)`. No two stored objects can be linked to each other or to a person.
- **Body.** `version | nonce | AES-256-GCM(seal key d, the RecordsFile envelope padded to a multiple of 1 KiB)`, with
  `version || d || n` as associated data, so a message cannot be moved, replayed or reflected.
- **Pulling.** On opening, on return to the front and about every 15 minutes in the background (`JobScheduler` on
  Android; `BGAppRefreshTask` on iOS, which runs when iOS allows). A pull reads `n + 1` until the relay answers 404,
  applies each message and then deletes it. A message in a format the app cannot apply is kept.
- **Resend after a long absence.** A phone that has not emptied its inbox for 6 days asks the other for a snapshot.
  It arrives at the next free number and carries the writer's next number, and the reader's count jumps there.
  Snapshots within one history replay safely.

### Roles

- Each phone's role (wife or husband) is its own setting; a phone without one asks "Whose phone is this?" before it
  shows or scans a code. The role travels in the summary.
- `author_role` is the role of the phone that created an entry (`AuthorRole.HUSBAND` joins `WIFE`) and stays on
  edit; `device_id` names the last editor.
- Both roles see the same screens. The role sets the reminder defaults (a husband's phone has onah, mikvah night
  and the Shabbos status on, and no hefsek or bedikah reminders), who is recorded as entering, and the first run.

### Ending and pairing again

- **Stop sharing,** on either phone, sends a sealed `end`, erases the keys and stops pulling. The other phone does
  the same on reading it and says "Sharing was stopped on the other phone." Each phone keeps what it has.
- **Remove from the other phone** is offered only on the wife's phone and honoured only by a husband's phone. It
  works when that phone opens the app within 7 days, and cannot undo an export; the screen says so.
- **A lost or replaced phone** is paired again from the phone that remains. A new pairing replaces the old one, so
  the old phone gets nothing new.
- **Keys** are new at every pairing and are not rotated on a schedule.

### The relay

- **What it is.** A Cloudflare Worker with an R2 bucket, on the owner's domain kept as a Cloudflare zone, with
  Workers Custom Domains supplying DNS and certificates. The owner runs no server.
- **API.** `PUT /m/{name}` (write once, at most 256 KiB), `GET /m/{name}` (200 or 404), `DELETE /m/{name}`,
  `PUT /h/{name}` (write once) and `GET /h/{name}`. Anything else is 404. The relay keeps no other state; an R2
  lifecycle rule removes objects after 7 days (R2 removes them within a day after that).
- **Code.** About 150 lines of TypeScript in `relay/`, GPL-3.0 like the rest of the repository, with no npm
  packages: only `Request`, `Response` and `crypto.subtle`. A test vector shared with the Kotlin tests proves both
  sides turn a capability into the same stored name.
- **Self-hosting.** The same handler runs in a Docker container on Deno, storing on disk (write to a temporary
  file, then link it to its name, which fails if the name exists; a sweeper removes files after 7 days), behind
  the host's own TLS proxy. The identical Worker can also be deployed to anyone's own Cloudflare account. The
  README shows both.
- **The "Sync server" setting.** Prefilled with the project's relay, replaceable with any HTTPS URL, with "Test"
  (write, read and delete a random name) and "Reset to default", and a link to the self-hosting instructions. It is
  set on the phone that shows the code, travels in the code, and is locked while paired: "Stop sharing to change
  the server." This is the setting F-Droid asks for to point the app at a self-hosted server.
- **Plan.** Workers Paid from launch, with a usage-based billing notification.
- **Request limits,** stated here once:

  | Layer | Key | Limit |
  |---|---|---|
  | Zone WAF rate-limiting rule, in front of the Worker | IP address | 50 per 10 s, then blocked for 10 s |
  | Worker rate-limit binding | capability (GET and DELETE) | 60 per 60 s |
  | Worker rate-limit binding | IP address (all methods) | 300 per 60 s |
  | Handler | body size | 256 KiB |
  | App | 429 or 5xx | treated as offline, with backoff |

  During pairing the hello and confirm slots are read every 3 s for at most 2 minutes, and snapshot chunks are
  paced so that two phones on one home connection stay under the WAF limit.
- **Logs.** The sensitive part is the data, which the relay cannot read. Request logs, which hold addresses, times
  and capability names, are allowed; the relay's code logs no bodies. The privacy policy says the relay's host sees
  addresses and times.
- **Names.** The domain, paths and anything shown to the user say nothing like mikvah, period or vest; "40seah" is
  fine.

### Screens and words

- All text is in the resource files in English, Hebrew and Yiddish, under `sharing_*`. Sharing sends no
  notifications, so nothing about it appears on a locked phone.
- **Sharing card:** "Show this calendar on another phone", or "Shared with the husband's phone · last heard 5 min
  ago".
- **Sharing page:** "Show a code" and "Scan a code"; the code page says "On the other phone, open Settings ›
  Sharing and tap Scan a code. The code works only while this screen is open."
- **Digits page:** "Type the number shown on the other phone."
- **Joining:** "Getting the calendar… 3 of 7", then any choice, then "Done. Both phones show the same calendar:
  412 entries, the latest on Tue, Dec 15."
- **Paired page:** the other phone's role, last heard, "Pair a different phone" and "Stop sharing", whose dialog
  says "Each phone keeps what it has now; new changes stay on the phone they were made on."
- **First run** starts with "Start a new calendar" or "Get the calendar from another phone".
- **Scanning** is a live scanner: CameraX with ZXing on Android, AVFoundation on iOS. The camera is asked for only
  when "Scan a code" is tapped. If it is refused, Android takes a photo through the system camera
  (`ACTION_IMAGE_CAPTURE`, into the app's cache, deleted after reading). The code is drawn by ZXing on Android and
  `CIQRCodeGenerator` on iOS, through one shared Compose piece. Android has no QR reader or writer of its own,
  so ZXing (Apache-2.0) is the one library needed; CameraX is AndroidX. The iOS camera reason reads "To scan a
  code shown on another phone."
- **What the app says when pairing goes wrong:**

  | Case | Text |
  |---|---|
  | The showing phone is offline | Code hidden: "Connect to the internet to show the code." |
  | The scanning phone is offline | "No connection. Connect and scan again." |
  | Not a sharing code | "This isn't a sharing code." |
  | Older or newer app, or another sync format | "Update the app on [this / the other] phone first." |
  | The phone's own code | "This is this phone's own code." |
  | Someone wrote the hello first | "Someone else answered this code. Make sure no one else can see the screens, then try again." |
  | No confirm within 2 minutes | "The other phone didn't answer. It may be the connection, or someone else answering the code. Check that no one else can see the screens, then try again." |
  | Wrong digits three times | "That number doesn't match. Show a new code and try again." |
  | Already sharing with another phone | Asks: "This replaces sharing with the other phone." |
  | A snapshot still arriving | "Waiting for the other phone to finish." Nothing is replaced yet. |
  | The code cannot be read | "Couldn't read the code." |
  | The relay cannot be reached | "Can't reach the sync server. Check the connection, or the Sync server setting." |
  | The relay answers 429 | Nothing; the phone retries quietly. |

## Consequences

- **Cost** grows at about half a cent per couple a month: $5 a month covers about 1,500 couples, and 10,000
  couples cost about $43. The background pull interval is what drives it. Abuse is bounded by the WAF rule and seen
  within a day through the billing notification; there is no hard cap.
- **To check when the relay is first deployed:** two writes to one `/h/` name give 412 and a delete gives 404;
  `If-None-Match: *` holds through the R2 binding; pairing at 3 s sees no 429; a flood of 100 requests in 10 s from
  one address is blocked, and the dashboard shows whether blocked requests count as Worker requests; a second link
  to one name fails in the container.
- **Costs the design accepts:** both phones stay open and online through pairing; both snapshots cross the relay
  even when one is set aside; "Keep both" brings in whatever the list shows; a switch of minhag on one phone and a
  one-rule edit on the other at the same moment combine two decisions; iPhones pull less often than every 15
  minutes in the background.
- **Code to come:** a `sync` package in `data`'s commonMain (envelope, names, outbox, cursor, pairing);
  `LocalStore.keepOnly`; the switch stamp in `SettingsRepository.saveHalachic`; `AuthorRole.HUSBAND`, with
  `EntryRepository.add` taking the phone's role; `ExportCipher` gaining key agreement and HMAC under a broader name,
  in docs/HELPERS.md; the Sharing pages in `ui`; the scanner and background job in `androidApp`; `relay/`; the
  manifest's `CAMERA` and its comment on `INTERNET`; the sync wire format in docs/FILE-FORMATS.md; PRIVACY.md.
- ADRs 0003, 0005, 0012, 0015, 0016, 0033, 0040 and 0042 state the parts of this decision they touch.
