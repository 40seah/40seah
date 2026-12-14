# 0039. Shared modules that a zmanim app can build on

- Status: Accepted
- Date: 2026-12-14

## Context

The owner wants a second, separate app that shows only zmanim, built from 40seah's zmanim engine, city list, design
and zmanim page, and wants the zmanim settings page built on the shared engine. Until now that code sat inside
`engine` and `ui`, beside the halachic rules and the niddah screens, so nothing could use the one without the
other. A zmanim app must not carry anything about niddah, in its code or in its text.

## Decision

Three shared modules hold what both apps use. Files moved into them as they were; their packages are unchanged
(`app.fortyseah.engine.time`, `app.fortyseah.ui.parts` and so on), so the move changed almost no imports. Renaming
the packages is left for later.

- **`:zmanim`** (no Compose): the engine's `time` and `place` packages, with their tests and the KosherJava
  comparison. `:engine` depends on it and passes it on, so `:data` and `:ui` see the same types as before. The city
  list tool depends on it alone.
- **`:design`**: `theme`, the shared `parts`, the date and time text (`text/DateTexts.kt`) and the shared colors
  (`model/Palette.kt`), with their text in three languages. It passes Compose and Material on to the modules built
  on it.
- **`:zmanim-ui`**: the zmanim page, place search, the zman rows, the twilight value and the city list file
  (`places.bin`), with their text.
- **`:ui`** keeps 40seah's own screens. It depends on `:data` and `:zmanim-ui`.

What had to change for the cut:

- **The hefsek deadline** was the one niddah rule in the shared clock. It is now an extension on `HalachicClock`
  in the engine's rules (`Timeline.kt`).
- **The twilight's stored form** (`encodeTwilight`, `decodeTwilight`) moved from the rules' `SettingsCodec` down to
  `TimeRules.kt`, because the twilight value in `:zmanim-ui` reads it.
- **The palette is two classes.** `Palette` in `:design` keeps the page, text and accent colors. 40seah's fills,
  ring, status words and calendar tints are `StatusColors` in `:ui`, read as `LocalPalette.current.status`. The
  mikvah's blue is the palette's accent, written once.
- **`Texts.kt` is two files.** Date and time text is `DateTexts.kt` in `:design`; the names of entries, onahs and
  statuses stay in `Texts.kt` in `:ui`. Two files of one package in two modules cannot share a name, since each
  becomes a class named after its file.
- **Text is split by module.** Each text is in the lowest module that shows it, once. Each module has its own
  generated `Res`; a file that shows another module's text imports that `Res` under an alias (`DesignRes`,
  `ZmanimRes`). The step that copies Hebrew and Yiddish to Android's old language codes is now written once, in the
  root build file, for every module with text.
- **Two 40seah pieces stay in `:ui`'s `parts`**: the round button with its status ring, and the tab and Undo bars,
  which are built on 40seah's own types.
- **A few declarations became public** because their callers are now in another module: `SheetPage`, `clockText`,
  and the text-fitting rules that `FitTextTest` checks.
- **Shared test helpers** (`thorough`, the CPU timer) moved to `:testkit`, which both `:zmanim` and `:engine` test
  with.

The build checks cover the shared modules: `DesignRulesTest`, `HelpersDocTest` and `StringsTest` read `design`,
`zmanim-ui` and `ui` from one list (`SourceScan.screenModules`), and `StringsTest` fails on a text written in two
modules. The screen tests stay in `:ui`, where their drawing support is. CI's path rules name the new folders: a
change under `zmanim/.../time` runs the full KosherJava comparison, and the iPhone simulator runs `:zmanim`'s tests.

## Consequences

Nothing changes on screen, and no stored data changes. A zmanim app can be added as its own app module on
`:zmanim-ui` without touching 40seah's rules, entries or database. Shared code has one home, so a fix reaches both
apps. `HalachicClock` still speaks of onahs (the day and the night as halacha counts them); that name stays until
the packages are renamed. A new piece goes in the lowest module that can hold it, and one built on 40seah's types
stays in `:ui`.
