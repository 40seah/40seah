# Changelog

What changed in each release of 40seah, newest first. Each version's section, headed `## <versionName>` and
nothing else, is that release's notes on GitHub; add it on `develop` before releasing (CONTRIBUTING.md). Write each
item on one line, since GitHub shows every line break in release notes.

## 0.1.2

### Added

- A Welcome screen opens the first run, with a notice that a rav has not yet reviewed the minhag presets. The notice also shows at the top of the Minhag card. The first run is now Welcome, Language and Home location; Today offers to add past periods afterwards.
- A bell on Today shows the app's notifications again: the next one to come, and earlier ones that still matter, so one that was swiped away can be read.
- Underlined halachic terms: tap one to see what it means. Settings, Help, Terms lists them all.
- The app works on phones on their side, tablets, foldables and split screen. Tablets get a navigation rail, and Today and the calendar scroll where the screen is short.

### Changed

- Halachic terms use common names, such as "seven clean days" and "Apart" instead of "Separated", in English, Hebrew and Yiddish.
- The Why is redesigned: tap Today's status word to see today's lines and onahs with every reason. The day card shows each onah's times and reasons directly.
- A shailah opens on the same Edit entry page as every entry, where it can be changed or deleted.
- Saved past periods in Settings open their entry. The open-shailos list and the week of bedikos have Back and a title, like the Settings pages, and answering Niddah on the list asks first.
- Back goes to Today from the other tabs, and every page returns where it was left, scroll included.
- The calendar and zmanim open faster.

### Fixed

- The export passphrase fields no longer complain while the passphrase is still being typed, clear once the file is saved, and are not offered to password managers.
- A bottom card pulled all the way up took no taps.
- A titled block's heading no longer sits on the card's edge, as on the week of bedikos.

## 0.1.1

### Added

- For testers: a Debug mode switch under Settings, Advanced. While it is on, the app keeps a short log on the phone, and "Report a problem" saves a report file to send by hand. The report holds the calendar data, so the page says so before saving. The app sends nothing itself.

### Changed

- Yiddish now reads right to left on Android, as Hebrew does. Before, the Yiddish text was laid out left to right.
- The Minhag card offers Chassidish, Sephardi (R. Ovadia Yosef) and Custom. Shulchan Aruch and R. Mordechai Eliyahu are no longer offered for now; a phone already using one keeps it until it changes to another minhag.
- The list of rules is now only on Custom's page, and choosing Custom starts from the minhag in use, unless Custom was edited before, in which case it returns as it was left.
- The day card no longer has the "What an onah forbids" row. The same text is under Help, Sources.

## 0.1.0

Initial release, for testing.
