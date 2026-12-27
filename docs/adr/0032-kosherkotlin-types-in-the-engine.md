# 0032. The engine uses KosherKotlin's own date types

- Status: Accepted, amended by [0109](0109-holidays-on-the-calendar-from-kosherkotlin.md)
- Date: 2026-12-14

## Context

[0004](0004-kosherkotlin-zmanim.md) put KosherKotlin behind the `Zmanim` interface so the library could be swapped.
The engine went further and copied the library's types: its own `HebrewDate`, `HebrewMonth` and a 62-entry `Parsha`
enum matched back to KosherKotlin's by name. The copies held nothing of ours.

## Decision

- Hebrew dates, months and parshiyos are KosherKotlin's `HebrewLocalDate`, `HebrewMonth` and
  `JewishCalendar.Parsha`, used directly in the engine and the screens. The engine exposes KosherKotlin as an `api`
  dependency.
- `Zmanim` stays: the zmanim cache and the tests are built on it.
- `YomTov` stays ours: KosherKotlin gives Yom Tov as integer constants, not an enum.

## Consequences

Swapping the library would now touch the screens' date code too. That is unlikely, and much cheaper than keeping
copies in step with a library we already depend on.
