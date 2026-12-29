# 0025. Built-ins first

- Status: Accepted; the city list hash is gone since [0033](0033-city-list-ships-in-the-app.md); amended by [0063](0063-back-goes-to-today-from-the-other-tabs-and-works-on-iphone.md), amended by [0091](0091-one-location-and-every-entry-confirmed.md), amended by [0105](0105-kosherjava-3-1-is-the-zmanim-reference.md), amended by [0121](0121-kosherkotlin-first.md),
  amended by [0137](0137-the-agent-files-are-for-two-apps.md)
- Date: 2026-12-13

## Context

An audit of the code looked for places where the app wrote by hand what the Kotlin standard library, kotlinx,
Compose and Material, the phone or a library the app already uses does already. It found sixteen. Most were small,
but two were security code (a SHA-256 and a PBKDF2 written out in Kotlin), one changed what people see (times
followed the app's language instead of the phone's clock setting), and every one was code to maintain and test.
The owner made "built-ins first" a hard rule, next to "no boilerplate, always DRY".

## Decision

- **Built-ins first is a hard rule,** at the top of AGENTS.md and CONTRIBUTING.md: before writing a helper, check the
  standard library, kotlinx, Compose and Material, the platform and the app's libraries, and use what they offer. Our
  own version stays only where the built-in cannot do the job, with a comment beside it saying why. CONTRIBUTING.md has
  a review checklist, which includes this rule, and every pull request is reviewed against it.
- **The city list's hash comes from the phone.** `PlaceListStore` is given the platform's SHA-256 (`MessageDigest` on
  Android, CommonCrypto's `CC_SHA256` when the iOS adapters come), and the engine's own is gone. This changes ADR 0013.
- **The export key comes from the platform's PBKDF2** (`SecretKeyFactory("PBKDF2WithHmacSHA256")`). ADR 0016 wrote it
  out over HMAC because providers once read the passphrase's characters differently. The JVM and every Android version
  the app supports (8 and later) read them as UTF-8, which is what the app has always used, so files made before open
  unchanged; a test holds a file made by the old code. Android's side was checked in the platform's sources for Android
  8, 10, 13, 14, 15 and 17, as the tests run on the JVM; opening an old file on a phone remains to be done. The
  passphrase still goes in as Unicode NFC. Half of a surrogate pair, where providers differ, becomes the "?" the old
  code made of it. This changes ADR 0016.
- **Times follow the phone's own 12 or 24 hour setting,** not the app's language. Before, Hebrew was always on the 24
  hour clock and English and Yiddish always on the 12 hour clock. Android answers through `DateFormat.is24HourFormat`,
  asked with the phone's own languages (`LocaleManager.getSystemLocales`): where the user has not picked a clock,
  Android decides by language, and its locale data puts Yiddish on the 24 hour clock, though a Yiddish speaker's phone
  in America shows 12 hours. The setting is read again whenever the app comes back to the front, and reminders ask it
  the same way when they are scheduled; a change made while the app stays in front, as in split screen, shows once it
  comes back to the front. iOS and the desktop window use the 12 hour clock until they supply the setting. This changes
  the clock part of ADR 0014.
- **The rest use what was already there:** Hebrew numerals from the numerals library KosherKotlin brings with it (now
  declared, to call it directly) and the length of a Hebrew month from KosherKotlin; clock times through
  kotlinx-datetime's format; `YearMonth` from kotlinx-datetime; a `Boolean` column through SQLDelight; the two small
  values stored as JSON through kotlinx.serialization classes; `Int.mod`; the back button through `BackHandler`;
  redirects followed by `HttpsURLConnection`; `CircleShape` and `Color.luminance()` from Compose; the Undo bar on
  Material's `Snackbar`; the calendar's settings strip on Compose's `anchoredDraggable`.
- **The open-shailos row swipes the way the phone's other apps do,** on Material's `SwipeToDismissBox` with its own
  settings. The app's rule was stricter: only a row let go past 96 dp answered, however fast the swipe. The owner chose
  the system's behaviour: a quick flick answers, and so does a row let go past half its width, or past 56 dp while still
  moving. OK still shows Undo, and Niddah still asks before it is recorded, so a slipped flick is easy to take back. The
  owner compared the two on a working mock-up first.

## Consequences

Less of the app's own code to maintain, and none of its own security code: the hash and the key derivation are the
platform's, tested by the platform. Stored data, files and settings are unchanged.

Some things look or feel slightly different. The Undo bar has Material's shadow and grows onto a second line at large
text sizes, where it used to cut the line off. A quick flick on an open shailah now answers it. On a phone set to the 24
hour clock, English and Yiddish show "16:29"; on a phone set to the 12 hour clock, Hebrew shows "4:29 אחה״צ". The
settings strip opens on a flick from 125 dp a second, Compose's figure, instead of 300 pixels a second.
