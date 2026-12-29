# 0091. One location, and every entry confirmed with its time and city

- Status: Accepted, amended by [0093](0093-reminders-keep-coming-when-the-app-is-not-opened.md), amended by [0102](0102-her-calendar-on-his-phone-read-only.md),
  amended by [0106](0106-one-location-page-for-every-screen.md),
  amended by [0110](0110-location-and-phone-services-in-the-shared-modules.md),
  amended by [0120](0120-a-mikvah-may-be-entered-before-its-night.md),
  amended by [0154](0154-an-onah-a-trip-made-shorter-goes-by-her-minhags-sefer.md),
  amended by [0163](0163-an-onah-after-a-trip-is-a-setting.md)
- Date: 2026-12-21
- Amends: [0014](0014-screens-theme-and-languages.md), [0015](0015-calendar-settings-first-run-and-reminders.md),
  [0022](0022-shailah-screens.md), [0025](0025-built-ins-first.md),
  [0057](0057-first-run-welcome-and-shorter-setup.md),
  [0069](0069-a-shailah-opens-on-the-entry-screen-like-every-entry.md),
  [0070](0070-close-for-a-task-back-for-a-place.md),
  [0074](0074-one-source-of-truth-for-every-calculation.md) and
  [0087](0087-her-ravs-answers-are-saved-beside-the-preset.md)

## Context

Sunset and nightfall decide which day an entry counts for and when mikvah night begins, and both depend on the city.
With location off, an entry silently got the home city, and nothing on screen said which city that was. The entry
screen offered only the current place and those of recent entries, so a new city could not be picked. The phone's last
place was kept beside home and preferred to it, even after location was turned off, so changing home then did nothing.
A save was confirmed by a bar with Undo for about ten seconds, with the type and time only, and an edit by nothing.

The owner asked for the app to be reliable: ask everyone for location, and confirm each entry with what was recorded,
when and where. Location cannot be required: App Store guideline 5.1.1(iv) says not to force consent, and to offer
another way, such as typing an address. The owner decided what follows on 21 December 2026, except where it says it was
settled while building.

## Decision

- **One location.** `AppModel.location` is the one place kept on the phone, with its `LocationSource`: `CHOSEN`, shown
  as "Default location", or `PHONE`, shown as "Last known location". Keeping one removes the other, and there is no
  home any more. With location allowed, a place the phone finds replaces a city she chose. Once location is off, the
  app opens on "Where are you?" and uses a place the phone found only after she confirms it there, where it is the
  first choice. Until she opens the app, reminders and a reminder's Done still go by it. A phone that held both keeps
  the phone's place if location is allowed, and otherwise home. Both rows stay on this phone.
- **Asked, never required.** The first run's last step says once why to allow location, with an "Allow location" button
  and the city search under it, and says nothing of it once location is allowed. The phone's prompt opens only from a
  tap. Continue waits for a city, found or picked, and Later is gone. The city search shows the same button while
  location is off, except for the Zmanim tab's other city. After two refusals on Android, or one on an iPhone, the
  button opens the phone's Settings. Location stays approximate and is read only while the app is open; no permission is
  added.
- **Every save is confirmed in one window.** `SavedDialog` shows the type, the day, the time, a shailah's answer and
  the city, and says when automatic location is off. A hefsek or mikvah shows its day or night, and a missed bedikah
  its day, as none has a time of its own. However an entry was saved, by the button, the countdown, a tick, a reminder's
  Done, an edit or an answered shailah, `AppModel.saved` keeps it waiting until she answers, also when the phone stops
  the app. Several waiting show one after another; past periods saved together show as one. It is never shown over the
  app lock.
- **The city is corrected there.** "I'm somewhere else", or "I was somewhere else" for an earlier day, opens the city
  search. With location off, correcting an entry of today also moves where she is; otherwise only the entry changes.
- **Undo is gone.** The window's Edit opens the entry, where Delete is. Delete asks first, showing the entry by the
  window's own lines (`entryLines`), and a deleted entry can still be restored from Recently deleted.
- **Every card names its city.** The city stands beside the times and days worked out for it, onah times and saved
  entries included, through `textInPlace` ("everything should have location, all cards should be the same"). With
  location off, Today has a "Change location" link, which names the city too. Reminders and notifications name no city.
- **A new time zone asks where she is.** When the phone's clock is not that of her place, `TravelDialog` asks where she
  is. "Still in ..." is remembered until the phone is in another time zone. With location on, the phone first gets 10
  seconds to find her; if it finds her on another clock than before, the window only tells her. Reading the time zone
  needs no permission, and it is compared on the phone.
- **The caution after travel always shows there.** When the move makes the seven clean days end sooner (ADR 0082), the
  window says to ask a rav, even when Today shows something else in its place. It reads one new fact of the snapshot,
  `Today.sevenDaysEndSooner`, from the same warning. No rule changes.
- **A mikvah recorded before nightfall counts.** Since 0.1.0 its time was rounded down to the store's milliseconds, a
  fraction of a millisecond before nightfall, so it never counted. `wholeMillisUp` rounds it up. Entries saved before
  are not repaired, as the owner decided, since the app is in beta.

Settled while building, not by the owner:

- **The app's own times are chosen again.** A time the app chose (a past period, a missed bedikah, a bedikah ticked for
  an earlier day, a hefsek or a mikvah) is chosen again in the corrected city, for the same day and onah. Keeping the
  clock time, as first designed, could put a bedikah from before sunset after it. A time she gave keeps its moment.
- **The order of entries stays.** Correcting a city never moves a hefsek or a mikvah past another entry, except that a
  mikvah is never put before nightfall in the new city, when it would not count. Where the order and a hefsek's own
  day conflict, the order wins, and Today shows the caution of a late hefsek. The engine decides this, in
  `Snapshot.timeInPlace` beside `usualTime`, and the app only stores its answer (ADR 0074). No rule or value changes.
- **A city she picks for a new entry is where she is.** With location off, saving a new entry of today with a city she
  picked on the entry screen moves where she is, as correcting it in the window does. A cancelled entry, an edit or an
  entry of another day moves nothing.
- **The caution also shows when she changes the city herself,** in Settings, in the window or with a new entry, if the
  seven clean days newly end sooner there. There is no greeting then, and no window without a new caution.
- **A city that arrives late reaches every entry made for now,** the one on the entry screen and all that wait to be
  confirmed, whether the phone finds it or she picks it to answer the question about the time zone. It never reaches an
  entry whose city she chose, one she edited, or one opened or saved before she last came back to the app.
- **An old place is not trusted.** A place the phone reports that is off the phone's own clock may be old. It is not
  greeted; the question decides once the 10 seconds end. It does not replace a city she chose that is on the phone's
  clock, unless she taps "Use current location".

## Consequences

Someone who declines location can use everything with a city she chose. Every save takes one more tap, and none is
missed. `LocationTest` holds the location, the first run, the city search and travel; `ConfirmationTest` the window, its
corrections and Delete; `TravelTest` the new fact; `SnapshotTest` where a moved hefsek or mikvah goes; and
`TabsScreenshotTest`, `ShailahScreenshotTest` and `ScheduledRemindersTest` which texts name a city.

### Known gap: reminders after travel

Reminders are set ahead for the city the app knows, and the phone's place is read only while the app is open. Until she
opens it after a trip, they go by the old city. In late December a reminder 15 minutes before sunset comes about an
hour early after New York to Miami, and about 45 minutes after sunset after Miami to New York, so she can miss a hefsek
or a bedikah. One could also fall inside Shabbat. The owner left this open on 21 December 2026. Four options, none
built:

- a morning reminder on a day with a deadline, whose tap opens the app and so refreshes the place;
- the city in each reminder's text, on the unlocked phone only;
- on Android, a notification when the phone's time zone changes, which already wakes the app. An iPhone cannot do this;
- location in the background, the only full fix. It needs the "always" permission and Google's review.

### Other known limits

- With location off, a trip inside one time zone is caught only if she notices the city's name.
- An old place on the same clock, such as Miami for Brooklyn, can still replace the city she picked.
- When she chose her city, location is on and the phone's automatic time zone is off, a real trip goes unnoticed.
- Someone who refused location twice in 0.1.3 may find that her first tap on "Allow location" does nothing. That version
  did not record that it had asked, so the app learns only from this tap that the phone shows no prompt; the next one
  opens the phone's Settings.
- Where a trip started is kept in memory only. If the phone stops the app between a stop on the way and her answer, the
  travel window can miss the caution.
