# 0106. One location page for every screen

- Status: Accepted, amended by [0110](0110-location-and-phone-services-in-the-shared-modules.md)
- Date: 2026-12-26
- Amends: [0091](0091-one-location-and-every-entry-confirmed.md)

## Context

"Where are you?" offered to allow location, the phone's place, the city search and recent places. The Zmanim tab's
Another city had only the search. ADR 0091 left "Allow location" out of it on purpose, and recent places were missing
without a reason. While another city showed, the globe went straight back to her own place, so a third city took two
trips. Only the search was in a shared module, and the rest was written on 40seah's own model.

The owner asked on 26 December 2026 for a single page, used in full everywhere, which a later app can use too, and for
the way back from another city to be on it, as "Use current location".

## Decision

- **One page.** `LocationChoices` in `:zmanim-ui` is the whole of it, with its text. It knows nothing of 40seah: the
  app passes what the phone says (`PhoneLocation`), its search and the recent places, and hears what was picked. The
  search alone can no longer be used by itself. `Location` and `LocationSource` moved there with it; the settings
  rows they are kept in stay in 40seah. Everything is in the `place` package, so it can move to another shared
  module in one piece.
- **40seah fills it in once.** `WhereChoices` reads the model for Settings, the first run, an entry's place and the
  Zmanim tab.
- **The globe always opens the page,** also while another city shows. The page then offers her own place: as "Use
  current location" when the phone finds it, and otherwise as her default or last known location. Picking her own place
  ends the other city (`AppModel.showZmanimAt`).
- **"Allow location" is on it too,** as on every page. A place the phone then finds is where she is for the whole app, as
  ADR 0091 has it. Picking any other city there still changes only the Zmanim tab.

## Consequences

- Going back from another city takes two taps in place of one, and going on to a third takes one trip.
- Recent places are still those of her entries. A city only looked up on the Zmanim tab is not kept, so no new data is
  stored.
- `LocationTest` holds the way there and back, and `TabsScreenshotTest` draws the page as `zmanim-city`.
