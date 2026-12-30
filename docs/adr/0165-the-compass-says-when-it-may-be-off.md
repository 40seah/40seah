# 0165. The compass says when it may be off

- Status: Accepted, amended by [0171](0171-the-compasss-number-itself-says-when-it-may-be-off.md)
- Date: 2026-12-29
- Amends: [0157](0157-a-compass-for-davening.md) (the page warned only when the phone did)

## Context

For the zmanim app alone. Metal in a house turned a phone's compass, and the page did not say so. It went by Android's
own report of the magnet sensor's accuracy, which says whether the compass is set and stays high near metal.

## Decision

- **The way the phone points is told in whole degrees** at the top of the page, beside the place, by the same heading the
  dial turns by. The number changes only 0.75 of a degree from the one shown, so it does not flicker (`steadyDegrees`).
- **A check mark or an exclamation mark stands before it,** and a question mark after it opens the same answer as Help. The
  exclamation mark and the warning under the dial come from the same check. The owner decided on both on
  29 December 2026.
- **The check is `CompassCheck`.** The app compares the field the phone feels with the earth's own at the place
  (`GeomagneticField`), to the east, north and down as the dial has them. What is between the two is metal or another
  magnet, or a dial that has not yet turned back from it. The compass may be off once that much could turn it by
  22.5 degrees, half of the way from north to northeast. In New York that is 8 microteslas, in Yerushalayim 11. It may be
  off also when the phone reports that it is not set.
- **A change is told once it has lasted a second,** so that lifting the phone quickly is not told as metal. Until the
  magnet's sensor has been read there is no direction and no mark.
- **The limit agrees with what was measured in buildings.** M. H. Afzal,
  [Use of Earth's Magnetic Field for Pedestrian Navigation](https://www.ucalgary.ca/engo_webdocs/GL/11.20330_MuhammadHarisAfzal.pdf)
  (University of Calgary, 2011), table 4-4, puts the limit for the level part of the field at 8 microteslas. He finds that
  the strength alone says little of the direction. The 15 microteslas of strength in the code of
  [a study of smartphones](https://github.com/tyrex-team/benchmarks-attitude-smartphones) let pass a room in which the
  field is a fifth too weak.

## Consequences

- Metal that turns the field and hardly changes it otherwise is not found. In a simulation of metal of up to
  60 microteslas on every side, with the dial at rest, the limit found 9 in 10 in New York, and 85 in 100 in Yerushalayim,
  of the directions that were more than 20 degrees off. So the mark is read aloud as "Seems accurate", and Help says that
  not every piece of metal is found.
- The field and true north are those of the place chosen. With a place where he is not, both can be wrong, and the mark
  tells it only where the two fields differ enough: not from New York to London, where true north is about 14 degrees
  off. Help says so.
- A phone without a magnet's sensor has no compass in this app.
- The iPhone app needs the same check when it gets a `PhoneCompass`. iOS also tells how far off its heading may be
  (`CLHeading.headingAccuracy`).
