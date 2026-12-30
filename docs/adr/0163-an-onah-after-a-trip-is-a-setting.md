# 0163. An onah after a trip is a setting, each minhag's by its own sefer

- Status: Accepted
- Date: 2026-12-29
- Amends: [0082](0082-the-open-cycle-follows-where-she-is-now.md) (the caution on the seven clean days is gone),
  [0083](0083-every-preset-in-one-table.md) ("left to her rav" in a cell is read no more),
  [0091](0091-one-location-and-every-entry-confirmed.md) and
  [0110](0110-location-and-phone-services-in-the-shared-modules.md) (the travel window has no caution, and an app is
  told of each move), [0147](0147-each-minhag-follows-its-own-sefer.md) (its lines on travel are gone),
  [0154](0154-an-onah-a-trip-made-shorter-goes-by-her-minhags-sefer.md) (it is built, and R. Ovadia Yosef's limit is
  not one on travel east) and [0162](0162-the-app-answers-for-each-minhag-and-leaves-no-rule-to-her-rav.md) (the two
  notes after a trip that it left are gone)
- Supersedes: [0084](0084-a-vest-onah-after-travel-east-asks-a-rav.md)

## Context

Only for 40seah. ADR 0154 has the ruling of each minhag's sefer on an onah that a trip to another time zone falls in,
with the pages, and the owner's decisions on it, and left the building for later. Until now every minhag kept the onah
by the place where she is, with a note to ask her rav where it began sooner there.

## Decision

- **One setting,** `vestos.onah-after-travel` (`OnahAfterTravel`), with a page and a row on the Custom list like any
  other rule:

  | Option | What it does | Minhag |
  |---|---|---|
  | `ENDED_IN_BOTH_PLACES` | The onah she travels in lasts until it has ended in both places | Chassidish, General Sephardi |
  | `ENDED_IN_BOTH_KAVUA_AND_BEINONIS` | The same, only for a vest kavua and onah beinonis | R. Ovadia Yosef |
  | `CUT_SHORT_OR_INTERVAL` | The same, only where she came to the new place after the onah began there; and an interval is kept by the place of the sighting it is counted from too, until her next one | General Ashkenazi, R. Willig |
  | `ONLY_WHERE_SHE_IS` | Only by the place where she is | Chabad, R. Mordechai Eliyahu |

- **R. Ovadia Yosef's limit has no direction.** Read again on 29 December 2026, YT 184:25 is on a woman who comes to a
  country where the sun sets sooner ("הנוסעת למדינה שהשקיעה מוקדמת"): she waits until the end of the day in the place
  she left, and for a vest that is not kavua he is lenient about that wait. America to Eretz Yisrael is his example of
  it, not a condition. Where the sun sets later she waits for it there, whatever the vest.
- **One place works it out.** `OnahsAfterTravel` gives an onah's times and the places they go by (`VesesOnah.beginsBy`,
  `endsBy`). Today, the calendar, the bedikos and the reminders all go by those times. A bedikah made in the added hours
  is in the onah.
- **What the sefarim do not name goes by the place where she is,** as ADR 0154 has it for an onah with no ruling. They
  add hours at the onah's end, so it begins where she is, also where it began sooner in the place she left. They speak
  of her vest, so an onah kept only before one, and one that asks only for a bedikah, are not made longer. Only the
  interval of Chayei Halevi, kept by both places, runs from the earlier beginning to the later end.
- **An interval goes by the place of the sighting it is counted from,** which the onah's reason names, and not simply by
  the latest entry's.
- **The app remembers the place she left and when** (`PlaceLeft`), on this phone, under `places-left`, when her place
  goes to one on another clock (`onAnotherClock`), found by the phone or picked by her. During the first setup nothing
  is remembered. A phone that shows another's calendar works it out from the places of its entries, as it does her place
  (ADR 0102).
- **A place counts only for an onah that was on when she left it,** there or where she is now, with a stop on the way as
  without one. The sefarim speak of a woman who travels on the day of her vest ("הנוסעת ממדינה למדינה ביום הוסת", SSH
  184:2:7), and Vestos Behalacha 184:4, siman 11, p. רסז [612303:290], on Shevet HaLevi, has a vest's day after the day
  of the trip go by the place where she is ("אזלינן בתר המקום שהיא נמצאת בו עתה"); so too p. ער [293]. So on a flight
  from New York to Jerusalem with a night in London, the onah of the day she flies on lasts until it has ended in
  Jerusalem and in London, and New York no longer counts. With a change of planes during the onah she left both while it
  was on, and both count. No sefer found speaks of a stop by name.
- **A city left again within the hour was picked by mistake** (`withoutMistakes`), and never counts. The hour is the
  app's own number, on what a mistake is and not on an onah: no trip reaches another clock and leaves it in less.
  Places are remembered for two days, more than an onah lasts at any two places, so none is dropped while it counts.
- **Where two onahs overlap, Today names the one that ends last,** as until then she is apart. An onah that begins
  sooner by another place is counted down to, and said as by day or at night, by when it begins where she is
  (`VesesOnah.beginsIn`). The card of the evening it is named by lists it also when it begins after midnight, with its
  weekday, and so does Today's Why.
- **The Why names the place,** on the day card and from Today: the onah lasts until it has ended there too, or begins
  when it does there. It does not send her to a rav. The times of an onah of a day or more carry their weekdays on
  Today.
- **The two lines that asked a rav are gone,** `RavLine.ONAH_BEGINS_SOONER` and `RavLine.SEVEN_DAYS_END_SOONER`, with
  the flag, the caution on Today and in the travel window, and their texts. They were the last, so `RavLine` is gone
  too, and a cell of the table can no longer leave anything to her rav. The seven clean days go by the place where she
  is for every minhag, as they did.
- **The travel window only asks or greets.** `LocationRules.moved` tells an app of each move, in the transaction that
  keeps it, and `Travel.Moved` holds the place alone.
- `OnahAfterTravelTest` holds each minhag's ruling, `PlacesLeftTest` what is remembered, and golden fixtures 146 to 149
  a trip in one history each.

## Consequences

- The rules number goes up to 15. An onah on the day of a trip can be longer than before for every minhag but Chabad's
  and R. Mordechai Eliyahu's, and for General Ashkenazi and R. Willig an interval after a period in another country
  also changes in calendars already saved. With no trip the onahs are as they were. In Custom, wherever its
  settings make two onahs overlap, such as a day onah until nightfall or one of at least twelve hours, Today now names
  the one that ends last.
- Where the sun sets after midnight, as in the far north in summer, the card of that evening now lists its night onah
  too, and not only the card of the date after it.
- The Chassidish preset has a new value, `ENDED_IN_BOTH_PLACES`, from Nitei Gavriel, Niddah 85:7.
- The Zmanim app is as it was: it never had a caution, and does nothing when told of a move.
- Known limits:
  - The app learns of a move when it next finds her or she says where she is, so the time she left is that moment.
  - A city picked by mistake and put right only after an hour counts as a place she was in, and can make the onah of
    that day longer. So does one on the clock of the city she was really in, when she flies before it is put right.
  - His phone knows of her trip by her entries, so it can show it later than hers, and in the meantime end the onah
    sooner.
  - Whether a vest kavua passed with a bedikah goes by the times of the place where the bedikah was made, as it did.
    Vestos Behalacha, p. רסז, has setting and uprooting a vest go by the place where she is. So a bedikah made only in
    the added hours does not count for that.
  - An onah made longer that runs into mikvah night does not move the mikvah or say anything of it.
  - Where the two places are so far apart that an interval's onah ends in one before it begins in the other, such as New
    York and Melbourne, the hours between are kept too: the owner's decision (2026-12-29), so that it stays one onah.
    Migdalos Merkachim says to keep both ("לחוש לשתיהם"), and nothing of the hours between.
- A whole day lost at the date line is still for later (ADR 0154).
