# Privacy, platform and dependencies

Source: CONTRIBUTING.md "Privacy and security rules", PRIVACY.md, ADRs 0005, 0015, 0019, 0040, 0049, 0050, 0091, 0095,
0098, 0102.

- No analytics, crash reporting, advertising or any SDK that sends data off the phone. No network call except
  those an ADR names.
- The relay gets a shared calendar only sealed, and only once she agreed (ADR 0102). It keeps the sealed files, the
  public keys of pairing and when each box was first written, and in memory its counts; no log and no name (ADR 0098).
  No key and no box's name goes into a log, a report, a backup or the address of a request.
- No new permission or entitlement without its reason in the pull request. Location stays coarse and is asked on
  the first run and from the city search, never required (ADR 0091).
  The camera only reads the code on his phone, is asked for as she scans it, and keeps no picture (ADR 0102).
- Notifications are private, with a public version that says only "Reminder", "Shabbat" or "Yom Tov". None fires
  on Shabbat or Yom Tov. The one exception: a phone that shows another's calendar goes by her city, not its own
  (ADR 0102).
- A problem report leaves the phone only by her own hand. The email holds her words, the app's version and language
  and the phone's model and system, nothing from the calendar (ADR 0095). A full report holds nothing the tester did
  not see and choose to save (ADR 0049), and on a phone that shows another's calendar nothing of it (ADR 0102).
- A new dependency needs a GPL-3.0-compatible license on the license check's allow-list, and the built-ins-first
  check: the standard library, kotlinx, Compose, Material, the platform or a library already in
  `libs.versions.toml` cannot do the job. Versions go in `libs.versions.toml`, never inline.
- Nothing public says how our own sync server is protected (no limits, rules, plan, costs or account settings), how it
  could be misused, or where the release or the repository is weak: not in a file, a commit message or a pull request.
  The exceptions are what PRIVACY.md has to tell and what the relay's open code does. `relay/wrangler.toml` is an
  example with made-up numbers.
- Nothing public lists what is open for the project's rav: no question, no "for the rav" mark, no review still owed, in a
  file, a comment, a commit message or a pull request. Such notes go to the owner. What the app itself says is not one:
  what she is to ask her own rav (ADRs 0086 and 0087), and that the presets are not yet reviewed (ADR 0057).
- No secret or signing key in the repository. The only keystore allowed is the public debug key.
