# Zmanim, the days they make, and places

How both apps work out times, how they tell them, and how they know the place. Where the two differ, it says which app.
The nightfall, dawn and candle lighting that 40seah starts with are by her minhag, in
[presets.md](../presets/presets.md) under "The edges of the onah". What a trip changes, and until when a day lasts, is
on [travel.md](travel.md).

## KosherKotlin works them out

- **KosherKotlin, because it runs on every phone.** KosherJava, which it is made from, is the known library, but it
  cannot run on an iPhone. So the tests compare the two, to within one second, in fifty cities from the far north to the
  far south. `docker/dev.sh ci` runs all fifty, and other runs five. They compare with the KosherJava version that
  KosherKotlin was made from, so the two versions go up together (`libs.versions.toml`).
- **A new version's times are taken as they are,** though some move by seconds. In 40seah an entry seconds from sunset
  can then count for another day, so `Engine.RULES_NUMBER` goes up too.
- **Its names too.** The parshiyos were once a typed list of ours. The names of the zmanim are texts of ours only
  because Yiddish needs its own. In 40seah the English and Hebrew ones are held to the library's, but for three that
  `LibraryZmanNamesTest` names, and the Zmanim app has the English names a luach has.

### Where ours is not the library's

Each of these is on purpose. Do not "fix" one by calling the library.

- **Candle lighting is always the set minutes before sunset.** The library never gives it before plag hamincha. With
  many minutes set, on a short day, that is later, and the hefsek's deadline on Erev Shabbos would move later with it.
- **Hebrew months are added one by one** (`plusHebrewMonths`), so from a 30th they stay on the 29th once a month had no
  30th. The library goes back to the 30th. Both this and candle lighting have a row in the table of rulings.
- **40seah's bein hashmashos of Rabbeinu Tam goes with whatever nightfall she has.** The library's goes with 72 minutes.
- **Kiddush Levana that falls by day is moved to the night here.** The library misses a nightfall after 12 AM.
- **The molad told on Shabbos Mevorchim is of the coming month.** The library's is of the month that ends.
- **Whether candles are lit before sunset or after nightfall** is worked out here, as the library does not say.
- **Ateret Torah's tzeis in Israel is 25 minutes after shkiah.** The library starts at 40 everywhere.

## Told to the minute, on the strict side

- **Each time goes to its strict side.** A deadline, and the start of an onah or a fast, go to the minute before. What
  permits, and the end of an onah or a fast, go to the minute after. With its seconds cut off, nightfall was told before
  it was night. Rounded to the nearest minute, a time can be lenient by half a minute (Yisroel Vehazmanim vol. 2, ch. 7,
  siman 2, item 10, p. 919).
- **One moment can have two minutes.** In 40seah the same sunset is 4:37 as the deadline of a hefsek and 4:38 as the end
  of an onah. Both are right, and what is counted goes by the exact moment.

## What the day has

- **Netz and shkiah are at sea level,** as most luchos have them, and times counted from them go by those.
- **One day of Yom Tov or two goes by the place's time zone** (`Place.inIsrael`), with no setting to force either.
- **For the Zmanim app the library says what a day is, but not from when until when.** `Observances.kt` has that: a fast
  is from dawn to nightfall, and Tisha B'Av from sunset. The Omer is counted from nightfall until dawn.
- **There Chanukah candles start at nightfall, as most poskim hold,** and he can pick 20 minutes after shkiah, or
  shkiah. On Friday they come before the Shabbos candles, and on Motzei Shabbos never before Shabbos ends.
- **The Zmanim app tells a molad by its civil date and the clock,** so it never has to say "night": 2 AM on the night
  after Thursday is "Friday, 2:00 AM". Only Saturday from 6 PM is "Motzei Shabbos", as people call it. The ring among
  the moons of Shabbos Mevorchim is on that date too, and there is none when it is before that Shabbos.
- **The card of Shabbos Mevorchim is the month and its molad alone,** by the owner's wish. It names neither the days of
  Rosh Chodesh nor Yerushalayim, by whose time a molad always is.

### Where the sun does not set, rise or get far enough down

- **40seah always has a time.** With no sunrise it is 6:00 AM, and with no sunset 6:00 PM. Nightfall in degrees that the
  sun does not reach is halfway from sunset to the next sunrise, and not the library's solar midnight. Where no sunrise
  follows it is 72 minutes after sunset. The day's card says that such times are approximate, and the Zmanim tab leaves
  a time the sun does not give empty.
- **The Zmanim app makes up no time.** It follows the majority of poskim, by `HalachicClock.sunDay`:

  | The sun | What the day goes by |
  |---|---|
  | Sets, but never gets as far down as nightfall | Its sunset, and the sun's midnight for nightfall |
  | Never sets | The sun due west for sunset, and the sun's midnight for nightfall |
  | Never rises, but there is light | Nightfall by degrees, if his is, with no sunset and no candle lighting |
  | Is past nightfall all day | Only midday and midnight, as no accepted opinion was found |

  The first and third are in Yisroel Vehazmanim vol. 1, siman 21, pp. 314-317. Where the sun never sets, each end is the
  stricter of two opinions: Rav Pealim vol. 2, Sod Yesharim 4, for sunset, and Teshuvos Vehanhagos 1:315 and 5:84 for
  nightfall. There no list gives shkiah or tzeis: the two are only for candle lighting, the end of Shabbos, a fast and
  the like. A time the day does not have says why.

## Height, in the Zmanim app

- **It starts at sea level, and he can pick the height of his town.** From higher up the sun is seen earlier in the
  morning and later in the evening, 4 to 5 minutes in Yerushalayim, whose luchos go by that. Poskim differ (Yisroel
  Vehazmanim vol. 2, ch. 7, siman 1, pp. 908 and 913-916).
- **Only netz and shkiah move, and what is told as one of them,** such as an alert or a fast that begins with shkiah.
  Tzeis, alos, chatzos and candle lighting do not. Chanukah candles 20 minutes after shkiah move with it. Beside a moved
  shkiah, any other time some minutes from it says "At sea level".
- **Only in Eretz Yisroel, above the sea.** Elsewhere a high town can lie on a plain that hides the last of the sun.
- **The height is the nearest town's on the city list.** It is kept with its place, so an alert need not open the list.
- **40seah never uses a height.** So it is given to the clock and is not in `TimeRules`, which are 40seah's too.

## The city list

- **It ships in the app.** It was once downloaded, and an update that asked for a newer one left her with none. A new
  list comes with a release, as [its README](../../tools/placelist/README.md) says.
- **A place takes the name and the time zone of the nearest town.** With no town within 50 km it has no name. Close to
  the border of a time zone the nearest town can be on the other side, and then she picks the city.
- **The West Bank's time zone is read as Israel's.** Most of Jerusalem is nearest to a town that the source of the list
  has in that zone. It once had two days of Yom Tov, and on some days was an hour off. Towns there that keep the other
  clock are now wrong on a few days, which was accepted.
- **40seah on Android can look a city up with Google, only if she turns it on.** The time zone still comes from the
  list, since Google gives none, and so does the answer when Google has none.

## Where the user is

- **One place is kept, picked or found by the phone.** There were once two, a home and the last one found, and changing
  the home did nothing.
- **Location is asked for and never required,** and is read only while the app is open. Until it is opened after a trip,
  reminders and alerts go by the old city.
- **A place the phone found may be old.** With location turned off, the app first asks whether it is still right. In
  40seah, one that is not on the phone's own clock does not replace a city she picked that is, unless she tapped "Use
  current location".
- **When the phone is on another clock than its place, the app asks where the user is.** With location on, the phone
  first gets 10 seconds to find out. "Still in" that city is remembered until the phone is in another time zone. A trip
  inside one time zone with location off is not noticed.
- **The two apps differ on a picked city** (`LocationRules`). In 40seah a place the phone finds takes its place, so that
  her days go by where she is. In the Zmanim app, where he can save cities and go from one to another, it stays until he
  picks "Use current location".

### The city of an entry, in 40seah

- **Every save shows its city, and she can correct it there.** The city decides the day an entry counts for, and one
  could once be saved in the wrong city with nothing on screen to say so.
- **With location off, a city she gives a new entry of today is also where she is.** With location on, for an older
  entry or for a saved one she opens, only the entry changes.
- **A time she gave keeps its moment in the new city. One the app chose is chosen again there,** for the same day: kept
  as it was, a bedikah from before sunset could come out after it.
- **A hefsek or a mikvah does not pass another entry** when its city is corrected (`Snapshot.timeInPlace`), but for a
  mikvah that would otherwise be before nightfall and not count.
- **A city the phone finds late reaches the entries made for now since she opened the app,** but not one whose city she
  chose, or one she edited.

## Where it is in the code

| What | Code | Tests |
|---|---|---|
| The library, and ours beside it | `KosherZmanim`, `TimeRules` | `KosherJavaOracleTest`, `LibraryZmanNamesTest` |
| Adding Hebrew months | `plusHebrewMonths` | `HebrewCalendarTest` |
| Rounding | `Rounding.kt`, `Zman`, `LuachZman` | `RoundingTest`, `RoundedMinutesTest` |
| The day, and the far north | `HalachicClock`, `SunDay` | `HalachicClockTest`, `SunDayTest` |
| Fasts, the Omer, Chanukah, Kiddush Levana | `Observances.kt` | `ObservancesTest` |
| Height | `PlaceHeight`, `PlaceIndex.heightAt` | `HeightTest`, `LuachModelTest` |
| The city list | `PlaceIndex`, `BundledPlaces`, `tools/placelist` | `PlaceIndexTest`, `BundledPlacesTest` |
| Where the user is | `LocationKeeper`, `LocationChoices`, `TravelDialog` | `LocationKeeperTest`, `LocationTest` |
| The city of an entry | `SavesModel`, `SavedDialog` | `ConfirmationTest`, `SnapshotTest` |
