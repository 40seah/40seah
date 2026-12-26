# 0098. The sync relay forgets its oldest box

- Status: Accepted
- Date: 2026-12-24
- Amends: [0051](0051-partner-sharing.md)

## Context

The relay of partner sharing holds sealed files it cannot read, under names only the two phones know. There are no
accounts and the code is public, so a stranger can do whatever the app does: not read or change a calendar, but fill the
relay and use up its requests. ADR 0051 named no hard limit on what it holds. It counted on the request limits, a paid
plan and a billing notice.

The owner asked on 22 December 2026 how to keep strangers out. Nothing does so without accounts. Tokens and proof of
work checked inside the Worker still cost a request each. Attestation by the app stores ties the relay to them and shuts
out other builds. A spending limit is not exact, and it stops everyone.

A relay with a cap has to do something when it is full. If it refuses, a stranger who fills it locks out every new
couple with a few hundred requests a day. If it forgets, the phones can repair it, since each still has what it sent.

## Decision

The owner decided on 22 and 24 December 2026. The relay's side is built; the phones' side comes with the rest of
sharing.

- **It forgets, and does not refuse.** The relay holds at most 16,000 boxes (`MOST_BOXES`), pairing boxes included. A
  new box beyond that takes the place of the one that was first written longest ago, and nothing says so: the next
  answer for the old one is 404. Writing to a box again keeps its place; deleting it and writing it again does not. No
  box is protected, since a stranger could take the protected places with files of one byte, and nothing is ever wiped,
  since that would remove couples and leave room for the stranger. The cap is about twice what the free plan's couples
  need: below that, couples would push each other out without end. `Forgetting` in `relay/src/forgetting.ts` does it for
  both hosts, and `aNewBoxTakesTheOldestsPlace` and the tests beside it hold it.
- **300 new boxes a day for each address group, while it is full.** The next one is refused with 429. A group is an IPv4
  /24 or an IPv6 /48. This is the one refusal left. It keeps one address from turning the whole relay over in an hour,
  and is high enough for couples behind one internet filter. A box that exists can always be written again. A new box is
  counted as its write begins, and those being written count as held, or many at once would all find the last place
  free. One that is not written is not counted. `Forgetting` counts, for the groups that `Writer` in
  `relay/src/worker.ts` gives it, and `anAddressPastItsShareIsRefusedOnlyWhenTheRelayIsFull` and the tests after it hold
  it. The container gives no group and so does not count: behind a proxy it sees only the proxy.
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
- **A rule in front of the Worker** blocks a request whose User-Agent is not the app's, or whose path is not a box's.
  The User-Agent is a fixed random word that says nothing about the app or the phone. It keeps out crawlers and no one
  else: it is in the public code. It never changes, or phones with an older version would be shut out.
- **A box's name stays out of Cloudflare's records.** Cloudflare records the address of each request for about a month,
  and R2 the names of the files it stores, on every plan and with no switch. Whoever has a box's name can fetch, replace
  or delete its sealed file. So the phones send the name in a header, `Sync-Box-Key`, to `/m` or `/h`, and the relay
  stores each file under the SHA-256 of the name. `boxOf` is the only code that sees the name, and
  `theNameIsStoredNowhere` holds it. The header and the paths never change, for the same reason as the User-Agent.
- **The free plan, and no server of our own for now.** This replaces 0051's "Workers Paid from launch". It moves to the
  paid plan as couples are added, well before the free plan's 100,000 requests a day run out.
- **The way out is kept.** Both hosts stay, and `handler.ts` reaches its files only through a store. If the relay is
  attacked, the same code runs in the container at a flat price, under the same name, and the phones refill it.

Not now: a server at a flat price, attestation by the app stores, a shared folder in place of the relay, and sending
only what changed.

## Consequences

- **A stranger can still stop syncing for a day,** by using up the free plan's requests from one address. The owner
  accepted this. Both calendars stay as they are, and his phone shows the dot.
- **A stranger can push files out,** and the phones put them back, usually within a day. That depends on her phone being
  woken in the background, which an iPhone does not promise. Until then his phone keeps the calendar it has.
- **The bill is bounded.** Storage cannot pass 4.2 GB, within what is free, and requests cannot pass the free plan's.
  What is left is R2's writes and listings beyond the free million: at most about $15 a month, if someone attacked the
  relay for the whole month.
- **Couples behind one internet filter share the 300.** While the relay is full, a pairing or a file put back can have
  to wait. What is already there goes on syncing.
- **His calendar can go without her stopping,** when her phone was broken or off for so long that he found no file on 30
  days. She shares again.
- **The counts can start again early,** whenever Cloudflare restarts the object.
- **Cloudflare still records each connection,** with its internet address, time and size, and we can see that record.
  The privacy policy has to say so. The owner accepted it, as a rented server would need upkeep and the policy would
  still name a hosting company.
- **The pairing box** is written once only as long as the relay holds it. His phone reads it within about 3 seconds, so
  taking its place needs the whole relay to turn over in that time, and a photo of the code.
- **About 4 more requests a day** for each couple, so the free plan holds about 3,800 couples.
- **A calendar over 256 KiB,** about 20 years of entries, cannot be shared, and her phone says so.
- **The relay keeps something besides the files:** their order, and the counts while it is full, both in memory. Until
  now it kept nothing else.
- **To check when it first goes online:** whether blocked requests count toward the daily 100,000; how Cloudflare's rate
  limiting counts IPv6 callers; that the rule lets a real phone of each kind through; that the oldest box goes when the
  cap is passed, also after the object slept; that the object stays awake while the relay is full; that no record in the
  Cloudflare account holds a box's name.
- The cap, the limits and the host can change without an app update. The User-Agent, the header, the paths, the file
  limit and what the phones do cannot.
