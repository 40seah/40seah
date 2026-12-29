# 0039. Shared modules that a zmanim app can build on

- Status: Accepted, amended by [0061](0061-each-module-tests-its-own-screens.md) and [0062](0062-the-app-s-tabs-in-material-s-navigation-suite.md), amended by [0107](0107-places-and-storage-in-modules-of-their-own.md),
  amended by [0110](0110-location-and-phone-services-in-the-shared-modules.md),
  amended by [0112](0112-the-month-calendar-in-a-module-of-its-own.md),
  amended by [0115](0115-an-apps-frame-in-a-module-of-its-own.md),
  amended by [0132](0132-the-zmanim-app.md),
  amended by [0159](0159-the-checks-run-before-a-push-and-shared-fixtures-stand-alone.md)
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
  `TimeRules.kt`, because the twilight value in `:zmanim-ui` reads it. The twilight editor's `encode` wrote the same
  form by hand; both now build it with `storedTwilight`.
- **The palette is two classes.** `Palette` in `:design` keeps the page, text and accent colors. 40seah's fills,
  ring, status words and calendar tints are `StatusColors` in `:ui`, read as `LocalPalette.current.status`, with
  `TINT_CONTRAST`. The mikvah's blue is the palette's accent, written once.
- **`Texts.kt` is two files.** Date and time text is `DateTexts.kt` in `:design`; the names of entries, onahs and
  statuses stay in `Texts.kt` in `:ui`. Two files of one package in two modules cannot share a name, since each
  becomes a class named after its file.
- **Text is split by module.** Each text is in the lowest module that shows it, once. Each module has its own
  generated `Res`; a file that shows another module's text imports that `Res` under an alias (`DesignRes`,
  `ZmanimRes`). Two texts that were the same in every language (`day_title`, `date_line`) are now one, shown
  through `dateLineText`.
- **The root build file sets up every Kotlin Multiplatform module once**: the desktop and iPhone targets,
  `kotlin.test` and `:testkit` for tests, a `quick` task that runs its JVM tests, and, for every module with text,
  Android resources and the copy of Hebrew and Yiddish to Android's old language codes. A module's own build file
  keeps its namespace, its dependencies and what is its own, such as the database or the iPhone framework.
- **`ZmanimDay` moved** from `AppModel.kt` (package `app.fortyseah.ui`) to `model/ZmanimList.kt`
  (`app.fortyseah.ui.model`), beside the rows it holds, since the zmanim page shows it.
- **Two 40seah pieces stay in `:ui`'s `parts`**: the round button with its status ring, and the tab and Undo bars,
  which are built on 40seah's own types.
- **A few declarations became public** because their callers are now in another module: `SheetPage`, `clockText`,
  and the text-fitting rules that `FitTextTest` checks.
- **Shared test helpers** (`thorough`, the CPU timer) moved to `:testkit`, which both `:zmanim` and `:engine` test
  with; their package is now `app.fortyseah.testing`, like the other fixtures there. The shared modules' tests reach
  `:engine` and `:data` through `:testkit`, as `:engine`'s did; none of it ships.

The build checks cover the shared modules: `DesignRulesTest`, `HelpersDocTest` and `StringsTest` read every
module with text (`SourceScan.screenModules`, found by its `composeResources` folder), and `StringsTest` fails on a
text written in two modules. `SharedModulesTest` fails when a word of 40seah's rules (niddah, hefsek, mikvah, vest
and the like) appears in the shared modules' code or English text, names such as `hefsekDeadline` included, and when
two modules hold a source file of the same package and name. Pure tests moved with their code (`ClockTextTest` to
`:design`; `TwilightValueTest` and `ZmanimListTest` to `:zmanim-ui`, the latter on the default `TimeRules`, which
are the Chassidish preset's); the screen tests, `FitTextTest` among them, stay in `:ui`, where their drawing support
is. CI's path rules name the new
folders: a change under `zmanim/.../time` runs the full KosherJava comparison, and the iPhone simulator runs
`:zmanim`'s tests.

## Consequences

Nothing changes on screen, and no stored data changes. A zmanim app can be added as its own app module on
`:zmanim-ui` without touching 40seah's rules, entries or database. Shared code has one home, so a fix reaches both
apps. `HalachicClock` still speaks of onahs (the day and the night as halacha counts them), and `TimeRules` cites
the Code of Jewish Family Purity for where they begin; `SharedModulesTest` allows "onah", and the names stay until
the packages are renamed. `:design` also holds tokens, icons and colors that only 40seah uses, because the design
system is one file of each kind; a zmanim app simply leaves them unused. A new piece goes in the lowest module that
can hold it, and one built on 40seah's types stays in `:ui`.
