# The shared modules

Source: ADR 0039, CONTRIBUTING.md "Shared helpers before boilerplate". `SharedModulesTest` and `StringsTest` check
part of this.

- `zmanim` (times, Hebrew dates, the city list), `design` (the theme, the shared pieces, date and time text),
  `zmanim-ui` (the zmanim page and the location page), `diagnostics` (Report a problem and debug mode) and the test-only
  `screenkit` (drawing support for screen tests) are shared with a zmanim app to come. They hold no niddah rule and no
  niddah text, in code, names, comments or strings: not niddah, hefsek, mikvah, bedikah, shailah, vest, kavua, sighting,
  stain, tevilah or their plurals, and not inside a name such as `hefsekDeadline`. "Onah" is the one word allowed.
- A rule or a piece built on 40seah's types stays in `engine`, `data` or `ui`. If a shared piece needs one, pass
  it in from `ui`; never import it.
- Put a new helper in the lowest module that can hold it: `zmanim` before `engine` before `data` before `ui`, and
  `design` before `zmanim-ui` before `ui`.
- Packages stay as they are (`app.fortyseah.engine.*`, `app.fortyseah.ui.*`). Never put a file with the same
  package and name in two modules.
- Each text lives in the lowest module that shows it, once. Another module's text is imported through its `Res`
  under an alias, `DesignRes` or `ZmanimRes`.
