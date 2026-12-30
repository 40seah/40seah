# 0167. A plain icon on the phone, and a choice of seven

- Status: Accepted
- Date: 2026-12-29
- Amends: [0134](0134-the-app-icon-is-forty-in-hebrew.md) (which icon the installed app has),
  [0136](0136-reminders-have-the-app-icons-letters.md) (the icon on Android's reminders),
  [0055](0055-iphone-builds-on-a-mac.md) (the iPhone's icons) and
  [0100](0100-setup-asks-the-minhag-and-shows-how-far-along-it-is.md) (a question more in setup on an iPhone)

## Context

Only for 40seah. ADR 0134 gave the app a מ׳ on a violet disc, in the stores and on the phone. A user wrote that the
icon before it, a plain ring, was inconspicuous and this one is not. The owner decided on 29 December 2026 that the
stores keep the מ׳, that the installed app starts with the ring, and that she can pick another icon. Google Play takes
the store's image apart from the app. The App Store takes it from the app's own icon, and its guideline 2.3.8 wants an
app's icons to be similar, so there the app cannot start with another: the owner decided that setup asks her instead.

## Decision

- **Seven icons,** `HomeIcon`: the ring, a calendar page, a notebook, a page, a check mark, a violet circle and the מ׳.
  They are layers of a launcher icon in `androidApp/src/main/res/drawable`, as ADR 0134 has it, on the same cream tile.
  A plain one is a single file: what is cut out of it is open, so it is its own icon in one color too.
- **Settings has an App icon card** (`AppIconChoices`), on his phone as on hers. The phone itself keeps the choice
  (`PhoneIcon`), so the app stores nothing, and a backup does not carry it to a new phone.
- **On Android each icon is an alias** of the app's one activity, and the one that is on shows (`AndroidIcon`). The
  activity is now `FortySeahActivity`, and the ring's alias has its old name, `MainActivity`, by which the home screen
  knows the app: so an update leaves the icon in its place there, as the ring. An alias once released is never renamed
  or removed, or a phone that has it on would lose the app's icon.
- **Android closes the app for it.** It does so by itself to an app opened from an icon that is gone. So the card asks
  first, and the app then closes at once. Android 8 and 9 show the new icon only about ten seconds later, so the card says
  that it can take a little.
- **On an iPhone the others are alternate icons** (`IosIcon`, `ASSETCATALOG_COMPILER_ALTERNATE_APPICON_NAMES`). It
  starts on the מ׳. A new phone's setup asks before its question on reminders (`SetupStep.ICON`), and iOS says itself
  that the icon changed. Whoever has the app already is not asked, and finds it in Settings and in Help, FAQ.
- **A reminder has the icon she has.** On Android it is the same drawing in one color (`onReminders`), read as each
  reminder shows; the letters' file is now `ic_stat_letters.xml`. An iPhone does so by itself.
- **Welcome keeps the מ׳,** which she has just seen in the store. The picture of a locked phone in setup has her icon.

## Consequences

- After the update the icon of whoever has the app on Android turns from the מ׳ into the ring. On an iPhone nothing
  changes.
- Another home screen than Google's may drop the icon when it changes, which was not tried. The app is then in the list of
  all apps.
- What the choice does not change: the name under the icon, and on Android the icon in the phone's own list of apps and
  in recent apps after a tap on a reminder, which is the ring.
- The image in Google Play is uploaded by hand and stays the מ׳.
- A new icon is a value of `HomeIcon`, a drawing, a launcher icon, a reminder's icon, an alias and an iPhone set.
  `LauncherIconTest` checks that both phones have every one, and draws the iPhone's images (README.md).
