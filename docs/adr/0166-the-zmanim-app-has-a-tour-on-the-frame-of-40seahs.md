# 0166. The zmanim app has a tour, on the frame of 40seah's

- Status: Accepted, amended by [0171](0171-the-compasss-number-itself-says-when-it-may-be-off.md)
- Date: 2026-12-30
- Amends: [0101](0101-a-tour-plays-the-app-itself-once-on-every-phone.md) (the tour's frame is shared now),
  [0115](0115-an-apps-frame-in-a-module-of-its-own.md) (`shell` stands on `store`)

## Context

For the zmanim app. The owner asked on 29 December 2026 for a tour of the new design, shown when he first opens the app
and found again in Settings, and on the same day for the new compass (ADR 0165) to be in it. 40seah has had one since
ADR 0101, which plays the app itself, but its frame was in `ui`, where the zmanim app cannot reach.

## Decision

- **One frame for both tours, in `shell`.** `TourPages` goes through the pages, `PlayedPicture` plays a page's picture
  with its one button, `PlayedAgain` opens what a picture plays anew each time, and `TourOffer` is the page after the
  questions that offers it. Their texts went with them. 40seah's `Tour` stands on it, and shows, says and does what it
  did. What is checked of the frame is checked once, in `shell`. Each app keeps its own pages (`TourPage`), its own
  made-up model, and the checks of what they play. `shell` depends on `store` for the kind of database a tour plays on
  (`PhoneApp.memoryDriver`), which each app's phone had said by itself.
- **It plays the app itself on a made-up day.** `TourDay` is the app's own model over a database that only exists while
  its page is open (`PhoneApp.memoryDriver`), at a clock that stands still, on a phone with a compass that the tour
  turns. Nothing of his is read or written (`theTourTouchesNothingOfHis`), and it asks for no permission.
- **Four pages play:** the banner, swiped to Kiddush Levana on a night of the Omer; adding a tile, the daf; a zman's
  sheet with all its shitos, and an alert before it; and the pull-down, with the compass, whose exclamation mark turns
  to a check mark before the phone is turned to mizrach. The finger can now swipe a `Banner` and pull a `PullDown`
  too, and while a sheet is up it finds only what is on it, as he would.
- **With less motion a page stands on the picture its title is about:** the shitos, and the open pull-down, not what
  the finger goes on to.
- **A fifth page shows the home screen widgets,** which are outside the app, so nothing plays. Its pictures are those
  of the phone's own list of widgets (`LuachPhone.widgetPictures`). A phone that gives none has no such page. A page
  says how low its picture may get (`TourText.floor`), and this one sooner scrolls than have its text too small.
- **Offered once, on a new phone.** After the questions comes the page that offers it. Not now, Done, Skip or Back on
  its first page is the end of it. Closed in the middle, it is offered again (`LuachSetting.TOUR_WAITS`). A phone that
  was set up before is not offered it: no version of this app has been released, and Settings has it for everyone.
- **Settings keeps it,** in a row of its own above Help.

## Consequences

A change to a screen changes the tour with it. A page whose steps change needs its `TourPage` changed: `TourTest` plays
each to its end in all three languages. A change to how a widget looks needs its pictures taken again, as
`docker/README.md` says, for the phone's list and the tour alike. The iPhone app gets the tour with its `memoryDriver`,
and its fifth page once it has widgets. The Hebrew and Yiddish texts need a native speaker's check.
