# 0033. The city list ships in the app, with Jerusalem on Israel's clock

- Status: Accepted
- Date: 2026-12-14

## Context

[0013](0013-place-lookup-and-city-list.md) downloaded the city list once, by hand, from 40seah/places, pinned by size
and SHA-256. A new list needed a new pin, and an app with a new pin deleted the old file, so the list was gone until
the user downloaded it again. An outside review also found that most of Jerusalem came out as `Asia/Hebron`: each
place took the time zone of the nearest GeoNames town, and around Jerusalem that is often an Arab village GeoNames
puts in the West Bank. Those places got two days of Yom Tov, the label "Palestinian Territory", and on days when the
two zones' clocks differ, times an hour off. Searches for "Beitar Illit", "Maale Adumim" and "Boro Park" found nothing.

## Decision

- **The list ships in the app**, as `ui/src/commonMain/composeResources/files/places.bin`, read with Compose
  Multiplatform's `Res.readBytes` on every platform. `BundledPlaces` reads it once per process, one caller at a time.
  The download, the pin, the hash check, the setup step and their texts are gone, and so is the `location` module:
  the opt-in Google lookup, all that was left of it, moved into the Android app. On Android, the app deletes a
  list downloaded before. A new list comes with an app update
  ([tools/placelist/README.md](../../tools/placelist/README.md)). The about screen credits GeoNames, whose data the
  app now carries (CC BY 4.0).
- **Israel's clock for the West Bank zone.** The list builder writes `Asia/Jerusalem` wherever GeoNames says
  `Asia/Hebron`. The app's users there (Jerusalem, Beitar Illit, Maale Adumim, Kiryat Arba) keep Israel's clock.
  Places saved with `Asia/Hebron` before (`Place.ON_ISRAELS_CLOCK`) use Israel's clock too, and count as Eretz
  Yisrael for one day of Yom Tov.
- **Jerusalem's neighborhoods.** The builder also reads GeoNames' whole-country files for Israel (`IL`) and the West
  Bank (`PS`), so neighborhoods such as Ramot, Gillo and Bet VeGan name a place. Places in those two countries are
  named without a country, since GeoNames' country for Jerusalem's neighborhoods is often wrong. GeoNames names
  Beitar Illit after the nearby village Battir; the builder renames it by id.
- **Search.** Latin alternate names are kept for neighborhoods everywhere and for every place in Israel and the West
  Bank (about 200 KB), as well as the Hebrew ones. Search keys drop doubled letters, so "Adumim" finds "Adummim".

## Consequences

- The app download grows by about 5.6 MB (the list compresses to half), and the 11.7 MB file on the phone is gone, so
  the phone stores less in all.
- The list is as old as the app; a fix to it needs a release. The places repository (40seah/places) is no longer read.
- Palestinian towns also get Israel's clock, which differs from theirs on a few days around the clock changes. The
  app is not made for them.
- A label is still the nearest named place, so a point between neighborhoods can take the name of the one next door.
- `INTERNET` is for Google lookup and partner sharing (ADR 0051).
