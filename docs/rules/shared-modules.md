# The shared modules

Source: ADRs 0039, 0107, 0110, 0112, 0115 and 0132, CONTRIBUTING.md "Shared helpers before boilerplate".
`SharedModulesTest` and `StringsTest` check part of this.

- `places` (a place, the city list and its search), `zmanim` (times, Hebrew dates), `store` (the database, the change
  log and the settings), `design` (the theme, the shared pieces, date and time text, the phone's display settings and
  language), `calendar-ui` (the month calendar, with what an app adds to a day passed in), `zmanim-ui` (the zmanim page,
  and her place: finding, keeping and picking it), `diagnostics` (Report a problem and debug mode), `shell` (an app's
  frame: its theme, how its pages move, its back stack, what its model knows of being on screen, its clock, What's new,
  Settings' frame with its search, the language card and the app's version) and the test-only `screenkit` (drawing
  support for screen tests) are shared with the zmanim app. They hold no niddah rule and no niddah text, in code, names,
  comments or strings: not niddah, hefsek, mikvah, bedikah, shailah, vest, kavua, sighting, stain, tevilah or their
  plurals, and not inside a name such as `hefsekDeadline`. "Onah" is the one word allowed.
- The zmanim app's own modules, `luach-ui` and `zmanimApp`, hold none of it either, and never depend on `engine`, `data`
  or `ui`.
- A rule or a piece built on 40seah's types stays in `engine`, `data` or `ui`. If a shared piece needs one, pass
  it in from `ui`; never import it.
- Put a new helper in the lowest module that can hold it: `places` before `zmanim` before `store` before `data` before
  `ui`, `zmanim` before `engine` before `data`, and `design` and `store` before `calendar-ui`, `zmanim-ui` and
  `shell`, which do not depend on each other, before `ui`.
- A shared module's packages begin with its name (`zmanim-ui`: `app.fortyseah.zmanim.ui`), and no other module has a
  file in them (ADR 0107).
- When code moves to another module, check that its tests and checks go with it: that lint, the Mac's iPhone tests and
  the build settings it relied on reach the new module. A test that opens the database runs on the iPhone only in
  `store` and `data`; elsewhere it goes in `jvmTest`.
- Each text lives in the lowest module that shows it, once. Another module's text is imported through its `Res`
  under an alias, `DesignRes`, `CalendarRes`, `ZmanimRes`, `DiagnosticsRes` or `ShellRes`.
