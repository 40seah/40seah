#!/usr/bin/env bash
# tour <label> [--lang en|he|yi]: first run and six screens per language into build/docker/tour/<label>/<lang>/.
# All data is synthetic: three made-up start dates and a place search, never a real history.
set -euo pipefail

WORKTREE=${WORKTREE:?run this through inside.sh}
APP_ID=app.fortyseah
INSIDE=$WORKTREE/docker/tools/inside.sh
LANGS=(en he yi)
label=${1:?usage: tour <label> [--lang en|he|yi]}
shift
if [ "${1:-}" = --lang ]; then
  [[ ${2:-} =~ ^(en|he|yi)$ ]] || { echo "usage: tour <label> [--lang en|he|yi]" >&2; exit 2; }
  LANGS=("$2")
fi
[[ $label =~ ^[A-Za-z0-9_-]+$ ]] || { echo "tour labels use only letters, digits, _ and -" >&2; exit 2; }

ui() { python3 "$WORKTREE/docker/tools/ui.py" "$@"; }
# Taps a string by name, then waits for the screen to settle.
step() { ui tap "$1" >/dev/null; sleep "${2:-1.5}"; }
# Only Hebrew has its own date picker; Yiddish gets the English one, left to right and month first.
add_past_date() {
  local year=$1 month=$2 day=$3 toggle_x=918
  [ "$lang" != he ] || toggle_x=$((1080 - toggle_x))
  step @past_add
  adb shell input tap "$toggle_x" 709 # the text input toggle has no text of its own
  sleep 1
  if [ "$lang" = he ]; then ui type "$day$month$year"; else ui type "$month$day$year"; fi
  sleep 0.5
  step @past_add
}

first_run() {
  step @setup_continue
  step @setup_continue
  step @place_search_hint 1
  ui type Brooklyn
  sleep 3
  # The first result row has no text of its own; it is centred, so it is the same in both directions.
  adb shell input tap 540 867
  sleep 1.5
  step @setup_continue
  add_past_date 2026 11 18
  add_past_date 2026 10 20
  add_past_date 2026 09 21
  step @past_went 1
  step @past_save
  step @setup_start 3
}

# Saves the phone's screen as <screen>.png of this language's tour.
snap() { mv "$("$INSIDE" shot "tour-$lang-$1")" "$out/$1.png"; }

screens() {
  snap today
  step @tab_calendar 2.5
  snap calendar
  # Wednesday of the third week sits in the centre column, which is the same in both directions.
  adb shell input tap 540 1233
  sleep 2.5
  adb shell input swipe 540 1300 540 500 600
  sleep 2
  snap daycard
  adb shell input tap 540 150 # the scrim closes the sheet
  sleep 1.5
  step @tab_zmanim 2.5
  snap zmanim
  step @tab_settings 2.5
  snap settings
  step @settings_minhag 2
  snap minhag
}

for lang in "${LANGS[@]}"; do
  out=$WORKTREE/build/docker/tour/$label/$lang
  rm -rf "$out"
  mkdir -p "$out"
  adb shell pm clear "$APP_ID" >/dev/null
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$lang" >/dev/null
  adb shell pm grant "$APP_ID" android.permission.POST_NOTIFICATIONS
  "$INSIDE" date "2026-12-14 10:00"
  sleep 4
  first_run
  screens
  echo "tour: $lang done"
done
echo "$WORKTREE/build/docker/tour/$label"
