# Notes for coding agents

Read `CONTRIBUTING.md` first; everything there applies. The points below are the ones most often missed.

- Branch from `develop` and open pull requests against `develop`. Never push or merge to `main`.
- Push a finished piece of work in one push: each push starts a CI run and cancels the one before it.
- Run `./gradlew quick` (ktlint and the JVM tests) before pushing, and `./gradlew ktlintFormat` to fix style.
- Keep it DRY. Use the helpers listed under "Keep it DRY" in `CONTRIBUTING.md` instead of writing boilerplate:
  a new halachic rule is one field plus one line in `SettingsCodec.rules` plus its strings; engine tests use the
  helpers in `History.kt`. If you find yourself copying a block, make a helper.
- Every halachic rule is a setting with a default. Do not change a Standard Ashkenazi default without saying so
  in the pull request; `SettingsTest.theStandardDefaultsAreUnchangedByThisRelease` will fail if you do.
- Halachic changes need a source and test cases. Fixtures are synthetic and say so; never commit a real history.
- All on-screen text goes in `ui/src/commonMain/composeResources/values*/strings.xml`, in English, Hebrew and
  Yiddish. Never call the seven days "clean". Notifications reveal nothing before the phone is unlocked.
- Nothing personal leaves the phone: no accounts, analytics, crash reporting or third-party SDKs that send data.
- Other apps (for example Luach) may be read as a reference for behaviour, but their code is never copied: every
  contribution must be ours to license under the contributor agreement.
- Record decisions that affect the architecture, privacy or rules as a new file in `docs/adr/`.
