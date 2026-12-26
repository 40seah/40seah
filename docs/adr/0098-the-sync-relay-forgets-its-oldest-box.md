# 0098. The sync relay forgets its oldest box

- Status: Accepted
- Date: 2026-12-24
- Amends: [0051](0051-partner-sharing.md)

## Context

The relay of partner sharing holds sealed files it cannot read, under names only the two phones know. There are no
accounts. ADR 0051 named no hard limit on what it holds.

A relay with a cap has to do something when it is full. If it refuses, new couples cannot begin. If it forgets, the
phones can repair it, since each still has what it sent.

## Decision

The owner decided on 22 and 24 December 2026. The relay's side is built; the phones' side comes with the rest of
sharing.

- **It forgets, and does not refuse.** The relay holds a set number of boxes (`MOST_BOXES`), pairing boxes included. A
  new box beyond that takes the place of the one that was first written longest ago, and nothing says so: the next
  answer for the old one is 404. Writing to a box again keeps its place; deleting it and writing it again does not. No
  box is protected, and nothing is ever wiped. `Forgetting` in `relay/src/forgetting.ts` does it for both hosts, and
  `aNewBoxTakesTheOldestsPlace` and the tests beside it hold it.
- **While it is full, each address group can make only so many new boxes a day** (`SHARE`). The next one is refused with
  429. This is the one refusal left. A box that exists can always be written again.
  `anAddressPastItsShareIsRefusedOnlyWhenTheRelayIsFull` and the tests after it hold it. The container gives no group
  and so does not count: behind a proxy it sees only the proxy.
- **The phones put back their own.** At every sync that sends nothing, her phone asks whether the relay still holds its
  file (`GET` with `If-None-Match: *`), and sends the calendar again if not. His phone asks about its receipt once a
  day.
- **The dot waits.** A missing file is ordinary now, so his phone says at once that the calendar may be old, and shows
  the red dot after a day without a file, or when a check then fails.
- **The notes that sharing is over** go into a new box: the phone deletes the file and then writes the note, so that it
  is the last one a full relay forgets. An hour or more later it looks whether the note is still there, and if not
  writes it again. And his phone removes the calendar by itself after 30 days on which it found no file, also when it
  lost its key. Only a check that the relay answered counts. A file that he has already and that was sent over 31 days
  ago counts as none, since a relay that keeps its word has deleted it.
- **The order is kept in memory only.** Each file in R2 carries the time its box was first written. One Durable Object,
  `Writer`, holds the list, takes every write and deletion, and stores nothing, so nothing in it can be restored. It
  reads the list from R2 when it wakes and when the day changes, and a timer keeps it awake while the relay is full,
  since the counts of the address groups are in its memory too. The container keeps the list in memory and reads it back
  from its files when it starts, where a file's own time stands for its birth.
- **At most 256 KiB a file.** Five years of entries are about 64 KB. `SealedFile.MAX_BYTES` and `relay/src/handler.ts`
  hold the same number.
- **The User-Agent** is a fixed random word that says nothing about the app or the phone. It is the same on every phone.
- **Our own server's settings are not in the repository.** `relay/wrangler.toml` is an example for others.
- **A box's name stays out of Cloudflare's records.** Cloudflare records the address of each request for about a month,
  and R2 the names of the files it stores, on every plan and with no switch. So the phones send the name in a header,
  `Sync-Box-Key`, to `/m` or `/h`, and the relay stores each file under the SHA-256 of the name. `boxOf` is the only
  code that sees the name, and `theNameIsStoredNowhere` holds it. The header and the paths never change, as older
  apps ask only there.
- **Both hosts stay.** `handler.ts` reaches its files only through a store, so the same code runs on Cloudflare and in a
  container, and the phones refill it after a move.

Not now: a shared folder in place of the relay, and sending only what changed.

## Consequences

- **The relay can be down, or forget a file before its time.** Both calendars stay as they are, his phone shows the dot,
  and the phones put the file back, usually within a day. That depends on her phone being woken in the background, which
  an iPhone does not promise.
- **Couples behind one internet filter share one count.** While the relay is full, a pairing or a file put back can have
  to wait. What is already there goes on syncing.
- **His calendar can go without her stopping,** when her phone was broken or off for so long that he found no file on 30
  days. She shares again.
- **Cloudflare still records each connection,** with its internet address, time and size, and we can see that record.
  The privacy policy has to say so. The owner accepted it, as a rented server would need upkeep and the policy would
  still name a hosting company.
- **The pairing box** is written once only as long as the relay holds it. His phone reads it within about 3 seconds.
- **A calendar over 256 KiB,** about 20 years of entries, cannot be shared, and her phone says so.
- **The relay keeps something besides the files:** their order, and the counts while it is full, both in memory. Until
  now it kept nothing else.
- The cap, the limits and the host can change without an app update. The header, the paths, the file limit and
  what the phones do cannot.
