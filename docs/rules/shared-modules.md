# The shared modules

Source: ADRs 0039 and 0107, CONTRIBUTING.md "Shared helpers before boilerplate". `SharedModulesTest` and `StringsTest`
check part of this.

- `places` (a place, the city list and its search), `zmanim` (times, Hebrew dates), `store` (the database, the change
  log and the settings), `design` (the theme, the shared pieces, date and time text), `zmanim-ui` (the zmanim page and
  the location page), `diagnostics` (Report a problem and debug mode) and the test-only `screenkit` (drawing support for
  screen tests) are shared with a zmanim app to come. They hold no niddah rule and no niddah text, in code, names,
  comments or strings: not niddah, hefsek, mikvah, bedikah, shailah, vest, kavua, sighting, stain, tevilah or their
  plurals, and not inside a name such as `hefsekDeadline`. "Onah" is the one word allowed.
- A rule or a piece built on 40seah's types stays in `engine`, `data` or `ui`. If a shared piece needs one, pass
  it in from `ui`; never import it.
- Put a new helper in the lowest module that can hold it: `places` before `zmanim` before `store` before `data` before
  `ui`, `zmanim` before `engine` before `data`, and `design` before `zmanim-ui` before `ui`.
- A shared module's packages begin with its name (`zmanim-ui`: `app.fortyseah.zmanim.ui`), and no other module has a
  file in them (ADR 0107).
- Each text lives in the lowest module that shows it, once. Another module's text is imported through its `Res`
  under an alias, `DesignRes` or `ZmanimRes`.
