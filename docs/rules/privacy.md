# Privacy, platform and dependencies

Source: CONTRIBUTING.md "Privacy and security rules", PRIVACY.md, ADRs 0005, 0015, 0019, 0040, 0049, 0050, 0091, 0095
and 0132. What only one app has to keep is in its own file, `40seah.md` or `zmanim-app.md`.

- No analytics, crash reporting, advertising or any SDK that sends data off the phone. No network call except
  those an ADR names.
- No new permission or entitlement without its reason in the pull request. Location stays coarse and is asked on
  the first run and from the city search, never required (ADR 0091).
- No notification fires on Shabbos or Yom Tov.
- A problem report leaves the phone only by the user's own hand. The email holds the user's words, the app's version and
  language and the phone's model and system, nothing else (ADR 0095). A full report holds nothing the tester did not see
  and choose to save (ADR 0049).
- A new dependency needs a GPL-3.0-compatible license on the license check's allow-list, and the built-ins-first
  check: the standard library, kotlinx, Compose, Material, the platform or a library already in
  `libs.versions.toml` cannot do the job. Versions go in `libs.versions.toml`, never inline.
- Nothing public says how our own sync server is protected (no limits, rules, plan, costs or account settings), how it
  could be misused, or where the release or the repository is weak: not in a file, a commit message or a pull request.
  The exceptions are what PRIVACY.md has to tell and what the relay's open code does.
- Nothing public lists what is open for the project's rav: no question, no "for the rav" mark, no review still owed, in a
  file, a comment, a commit message or a pull request. Such notes go to the owner. What an app itself says is not one:
  what to ask one's own rav (ADRs 0086, 0087 and 0132), and that 40seah's presets are not yet reviewed (ADR 0057).
- A citation gives the page as the sefer prints it. It never says in which library or program the sefer was read, nor
  gives that library's own number for the sefer or the page.
- No secret or signing key in the repository. The only keystore allowed is the public debug key.
