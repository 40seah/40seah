# 0013. Place lookup: one interface, a pinned offline city list, and time zones from it

- Status: Accepted (parts changed by ADR 0025; lookups carry no elevation since [0031](0031-booklet-rules-fixed-in-code.md), and the zmanim app asks for it on its own since [0156](0156-netz-and-shkiah-as-seen-from-a-height.md)); the list ships in the app, with no download or pin, since [0033](0033-city-list-ships-in-the-app.md), amended by [0107](0107-places-and-storage-in-modules-of-their-own.md)
- Date: 2026-12-12

## Context

ADR 0006 chose an offline city list as the default place lookup, downloaded once and verified by SHA-256, with
Google or Apple lookup opt-in. M4 builds it. Android's Geocoder and Apple's geocoder give no time zone, and the
spec asks for coordinates to time zone on both phones.

## Decision

- `LocationService` in `engine` (`app.fortyseah.engine.place`) has three operations: coordinates to place,
  name or US ZIP code to places, and coordinates to time zone. A lookup keeps the coordinates and adds a
  label, an IANA time zone and an elevation.
- The city list is GeoNames' `cities1000` (populated places over 1,000 people, about 150,000, without
  historical or abandoned ones) plus GeoNames' US ZIP codes. Hebrew names from GeoNames' alternate names are
  kept as extra search keys; other alternate names are left out to keep the file small.
- File format version 1 (`PlaceFile`): a little-endian, column-by-column binary file read straight into arrays,
  with search keys pre-sorted for prefix search. Reading checks every count, offset and index. The writer
  lives next to the reader, so the build script and the app share one implementation.
- `tools/placelist` builds the file; the **City list** workflow builds it as a run artifact. It is published by
  committing it to the public repository 40seah/places (Dec 12: phones cannot download a private repository's
  release files). A published file is never replaced.
- The app pins the file's URL at that commit, its size and SHA-256 (`PlaceLists.CURRENT`). `PlaceListStore` refuses any download
  of another size or hash before saving it, checks the saved copy again on every load, and deletes and
  downloads again a copy that fails. SHA-256 is plain Kotlin in `engine`, checked against the standard vectors
  and the JDK.
- Search: prefix match on a normalized key (lowercase, marks and quotes dropped, other punctuation as spaces);
  exact names first, then by population. A comma or a last word naming a state, province or country narrows
  the results. Three or more digits search US ZIP codes.
- Coordinates to place and to time zone use the nearest town, found through a one-degree grid. The label is
  left out when the nearest town is more than 50 km away. Elevation is the town's, raised to 0 below sea level.
- The time zone always comes from the city list, even when Google or Apple names the place, because they give
  none. With no city list yet, a current-location entry uses the phone's own time zone with no label, as the
  spec allows; Google results with no time zone are left out.
- The opt-in Google adapter (`GoogleLocationService`, Android) uses Geocoder's listener on Android 13 and later
  and the blocking call off the main thread before that. When it has no answer (no network), the city list
  answers instead (`ChosenLocationService`). The choice is the per-phone setting `place-lookup`.
- The download is plain `HttpsURLConnection` with a generic user agent, HTTPS redirects only, and a size cap.
  The file is kept in Android's no-backup storage, since a new phone downloads it again.

## Consequences

- The nearest town's time zone can be wrong within a few kilometres of a time zone border with no town on the
  near side. Places are city-level anyway (spec), and the user can correct the place.
- The city list and the GeoNames credit (CC BY 4.0) must appear on the about screen.
- The repository is private today, so the release file cannot be downloaded without signing in until the
  repository is public.
- The first list, `places-2026.12.12`, has 172,329 towns and 41,488 US ZIP codes in 11.3 MB, more than the spec's
  "few MB". It is downloaded once.
- iOS still needs its downloader, file store and Apple geocoder adapters; the shared code needs no change.
