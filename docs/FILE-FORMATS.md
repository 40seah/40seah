# File formats

The two binary files the app reads and writes. A change to either raises its version byte.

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
