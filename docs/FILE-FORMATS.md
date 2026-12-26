# File formats

The binary files the app reads and writes, the code and names of sharing, and the text file of a problem report. A
change to a binary file raises its version byte.

## Offline city list (`PlaceFile`, version 1)

Little-endian, column by column, so the app reads it straight into arrays. The build script, the tests and the
app share one reader and writer.

```
magic "40SEAHPL", u16 version, str source
u16 count, str[]                      time zone IDs
u16 count, (str code, str name)[]     countries
u16 count, (u16 country, str code, str name)[]   first-level divisions (states, provinces)
u32 N; i32 lat[N], i32 lng[N] (1e-5 degrees); i16 elevation[N]; u16 tz[N], country[N], admin1[N]
       (0xFFFF for none); i32 population[N]; names column
u32 K; i32 place[K]; keys column (normalized search keys, sorted bytewise)
u32 Z; i32 lat[Z], lng[Z]; u16 country[Z], admin1[Z]; codes column (sorted); place names column
column: i32 end[n], u32 length, UTF-8 bytes. str: u16 length, UTF-8 bytes.
```

## Encrypted export (`ExportFile`, version 1)

The `RecordsFile` JSON, sealed with a key derived from the user's passphrase. All numbers are big-endian:

```
8 bytes "40seahX\n", u8 format version (1), u8 key derivation (1 = PBKDF2-HMAC-SHA256),
u32 iteration count, 16-byte salt, 12-byte nonce, AES-256-GCM ciphertext and tag
```

The whole header is the associated data, so changing any of it fails the tag.

## Sharing: the code, the keys and the boxes (`ShareCode`, `ShareKeys`)

The QR code on his screen is text, base64url without padding, of:

```
u8 format version (1), 65-byte P-256 public key (X9.63: 04, x, y), u8 length, relay's address in UTF-8
```

An empty address is the standard server. Any other is https, without a trailing slash.

Everything else is derived, with HMAC-SHA256 and HKDF (RFC 5869, SHA-256), so both phones reach it on their own. A
change to a label gives other keys and names, so a new form gets a new number at a label's end:

```
root           HKDF-Extract(salt: his public key, then hers; input: the 32 bytes of their P-256 key agreement)
calendar key   HKDF-Expand(root, "40seah calendar key 1", 32)
calendar box   HKDF-Expand(root, "40seah calendar box 1", 32), as base64url: 43 characters
receipt key    HKDF-Expand(root, "40seah receipt key 1", 32)
receipt box    HKDF-Expand(root, "40seah receipt box 1", 32), as base64url
pairing box    HMAC-SHA256(key: "40seah pairing 1", his public key), as base64url
```

## Sealed file (`SealedFile`, version 1)

What the relay holds in the calendar's box and in the receipt's, each under its own key:

```
u8 format version (1), 12-byte random nonce, AES-256-GCM ciphertext and tag
```

The associated data is the version byte and then the box's name in ASCII, so a file opens only in its own box. Opened,
its first byte says what follows:

```
0   a note: "ended" or "stopped" in ASCII
1   a text, compressed as zlib data (RFC 1950): the JSON of CalendarFile or Receipt, whose unknown fields are ignored
```

**The form of a note is frozen.** Whatever comes later, a note is version 1, kind 0 and one of those two words, so a phone
with an old version still learns that sharing is over. `SealedFileTest` holds two for good, and checks that new ones are
written the same way.

A receipt's `checksum` is the SHA-256, as base64url, of the calendar's records in order of table and then row id: each
record's table, row id and stored text in UTF-8, each of the three after its length as a big-endian u32. It is over the
text as it was sent, so a field that one of the phones does not know changes nothing. `ChecksumTest` holds one for good.

A version, a kind or a note that the app does not know is from a newer one, and so is a calendar it cannot take, such as
one with a time outside 1899 to 2199, in a record or its own. A file that does not authenticate, or opens to over
16 MiB, is unreadable.

## Problem report (`Report`, text)

A UTF-8 text file a tester saves and sends (ADR 0049), named `<app>-report-<date>.txt` (the date in UTC). Each section
starts with a line `==` and its title, then its text, with a blank line between sections:

```
== Report           App and version, phone, language, when it was made
== What happened    the tester's own words
== <app sections>   40seah: Settings (key = value), Records (the RecordsFile JSON), Worked out,
                    Sharing (while the phone shares: how syncing stands)
== Debug log        the log's lines, oldest first
```

Section titles and the app's sections are in English, whatever the app's language: the file is for the developer. While
the phone shows another's calendar, Settings lists only its own, and there is no Records or Worked out.
