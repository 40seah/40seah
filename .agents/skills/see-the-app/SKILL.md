---
name: see-the-app
description: "Run 40seah on the Docker emulator and look at a change in English, Hebrew and Yiddish, light and dark, before and after. Use after any change to a screen, a text, a notification or a layout, and whenever asked to run, screenshot or check the app."
---

# See the app

The commands and the before-and-after steps are in `docker/README.md` ("Commands" and "Reviewing a UI change").
Read that file first; this skill says only when to use which, and what to look for.

Never run `./gradlew`, `docker compose` or `adb` on the host. Everything goes through `docker/dev.sh`.

## Pick the smallest check that shows the change

| What changed | Run |
|---|---|
| Logic in `model/` only | `docker/dev.sh quick` is enough |
| A piece in `parts/` or `theme/`, or a whole screen | the before-and-after tour in all three languages, then `compare` |
| One screen, one language's text | `ui tap` your way there, then `shot` in each language (`app reset he`, and so on) |
| A notification, the lock screen, app lock | `phone pin on`, `phone lockscreen hidden`, `ui lock`, then `shot` |
| A date-dependent screen (mikvah night, Shabbos) | `date "YYYY-MM-DD HH:MM"` first |
| Motion | `record start` / `record stop`, then read its frames |

Without KVM, run `docker/dev.sh screenshots` and read each module's `build/screenshots/` instead.

## Look at every image

Open and look at each image you made. For each one, check:

- Hebrew and Yiddish are laid out right to left: chevrons, back arrows and swipes point the other way.
- No text is cut, overlapping or wrapped inside a word, at the default size and at a large font size.
- Dark mode reads as well as light.
- Nothing on the lock screen says what the app is for.
- Only what you meant to change changed: `compare` lists screens that differ.

Report what you saw, screen by screen, with the image paths under `build/docker/`. Say plainly when you could not
check something, such as an emulator that would not start.
