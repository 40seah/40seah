# The shared modules

Both apps are built on these, so a change here reaches both.

Source: ADRs 0039, 0107, 0110, 0112, 0115, 0132, 0146, 0159
and 0166, CONTRIBUTING.md "Shared helpers before boilerplate".
`SharedModulesTest` and `StringsTest` check part of this.

- `places` (a place, the city list and its search), `zmanim` (times, Hebrew dates, the minhag groups), `store` (the database, the change
  log and the settings), `design` (the theme, the shared pieces, date and time text, the phone's display settings and
  language), `calendar-ui` (the month calendar, with what an app adds to a day passed in), `zmanim-ui` (the zmanim page,
  and the user's place: finding, keeping and picking it), `diagnostics` (Report a problem and debug mode), `shell` (an
  app's frame: its theme, how its pages move, its back stack, what its model knows of being on screen, its clock, What's
  new, Settings' frame with its search, the language card, the app's version, the frame of its tour, and setting
  and showing its notifications)
  and the test-only `testing` (places, clocks and stores for tests) and `screenkit` (drawing support for screen tests)
  are the shared modules. They hold no niddah rule and no niddah text, in code, names, comments or strings: not
  niddah, hefsek, mikvah, bedikah, shailah, vest, kavua, sighting, stain, spotting, tevilah or their plurals, and not
  inside a name such as `hefsekDeadline`. "Onah" is the one word allowed.
- Nor do they hold either app's own words or colors. An app passes them in, as the zmanim app passes its palette to
  `AppTheme` and its names of the zmanim through `LocalZmanNames`. What is left from before the second app is 40seah's
  `Palette.of` in `design`, which a theme given no palette takes, and the full report's words in `diagnostics`, which
  only 40seah offers. A comment says "the user"; older ones still say "she".
- What a shared module shows on a locked phone, names, logs or saves reaches 40seah's user too, so it keeps "Discretion"
  and "Sharing, the camera and reports" of `docs/rules/40seah.md`.
- A rule or a piece built on one app's types stays in that app's modules: `engine`, `data` or `ui`, or `luach-ui`. If a
  shared piece needs one, pass it in; never import it. A shared piece takes what it shows and what it may do, never an
  app's model.
- Put a new helper in the lowest module that can hold it: `places` before `zmanim` before `store` before `data` before
  `ui`, `zmanim` before `engine` before `data`, and `design` and `store` before `calendar-ui`, `zmanim-ui` and
  `shell`, which do not depend on each other, before `ui` and `luach-ui`, which never do either.
- A shared module's packages begin with its name (`zmanim-ui`: `app.fortyseah.zmanim.ui`), and no other module has a
  file in them (ADR 0107), but for `testkit`, whose fixtures are in `testing`'s package (ADR 0159).
- When code moves to another module, check that its tests and checks go with it: that lint, the Mac's iPhone tests and
  the build settings it relied on reach the new module. A test that opens the database runs on the iPhone only in
  `store` and `data`; elsewhere it goes in `jvmTest`.
- Each text lives in the lowest module that shows it, once. Another module's text is imported through its `Res`
  under an alias, `DesignRes`, `CalendarRes`, `ZmanimRes`, `DiagnosticsRes` or `ShellRes`.
