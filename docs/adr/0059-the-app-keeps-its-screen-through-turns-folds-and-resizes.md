# 0059. The app keeps its screen through turns, folds and resizes

- Status: Accepted
- Date: 2026-12-17
- Amends: [0009](0009-ci-and-ios-project.md)

## Context

On Android the app was never held to portrait, and it targets API 37. From Android 16, a tablet or an unfolded
foldable ignores an app's orientation and resize limits, and from API 37 an app cannot opt out. So the app runs in
landscape, on tablets, folded and unfolded, and in split screen, whatever it asks for.

The owner had the app tried on the emulator on 17 December 2026. Turning the phone rebuilt the activity, which closed
an open dialog and lost what was typed in it, such as a note not yet saved. The entry itself was kept, since
`AppModel` lives in the application.

Android advises a Compose-only app to handle size changes itself rather than be rebuilt. The usual other fix,
`rememberSaveable`, would put a typed note or an export passphrase into the saved-state bundle, which the system keeps
outside the app. The owner asked on 17 December 2026 for this to be done as best practice has it.

## Decision

- **No rebuild on a size change.** `MainActivity` handles `orientation`, `screenSize`, `smallestScreenSize`,
  `screenLayout`, `keyboard` and `keyboardHidden` itself (`android:configChanges` in AndroidManifest.xml). A turn, a
  fold, a split-screen resize or a keyboard redraws the screens in place, so what is held in `remember` stays, such as
  an open dialog and what is typed in it. API 37 no longer rebuilds for a keyboard; the two keyboard values are for
  older Android. A new language, a change of light and dark, of font size or of display size are left to rebuild the
  activity: they change the resources and the theme it reads when it is made, and a person makes them rarely.
- **Nothing more goes into saved state,** for privacy. If Android ends the app's process in the background, an open
  dialog and what was typed in it are still lost, as before.
- **Every app declares it.** A library cannot set this for an app, so every app built on the shared modules, the
  zmanim app too, declares the same in its own manifest. `ConfigChangesTest` checks each app's launcher activity.
- **The tests rerun when a manifest changes.** `ui/build.gradle.kts` lists each app's manifest and resources among
  the files its JVM tests read, as it lists the code and the docs. CI no longer skips the JVM job for a change to the
  Android app: those tests read its code, resources and manifest. `CiTriggerTest` checks that CI starts a run, and
  its JVM job, for a change to each doc on Gradle's list, since GitHub's trigger cannot read it.

## Consequences

- An open dialog survives turning the phone, folding or unfolding it, resizing a split screen and opening a keyboard.
- A new language, a change of light and dark, of font size or of display size still rebuilds the activity, so a
  dialog open at that moment closes unanswered (`askFirst`). If a fold moves the app to a screen of another density,
  that rebuilds it too; whether a given foldable does is not checked.
- CI runs the JVM job for any change to the Android app, which it skipped before, and an edit to CI's workflow reruns
  `ui`'s JVM tests rather than taking them from the build cache.
- A screen that lays out differently for the new shape is the subject of its own records.
