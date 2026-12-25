#!/usr/bin/env bash
# tour.sh <lang>...: screenshots three pages of the first run and six screens per language into $TOUR_DIR/<lang>/.
# All data is synthetic: three made-up start dates and a place search, never a real history.
set -euo pipefail

WORKTREE=${WORKTREE:?run this through inside.sh}
TOUR_DIR=${TOUR_DIR:?run this through inside.sh}
INSIDE=$WORKTREE/docker/tools/inside.sh

ui() { "$INSIDE" ui "$@"; }
# Taps a string by name, then waits for the screen to settle.
step() { ui tap "$1" >/dev/null; sleep "${2:-1.5}"; }
# Positional taps cannot fail on their own, so each is followed by a check that the expected text is on screen.
expect() { ui pos "$1" >/dev/null || { echo "tour $lang: $1 is not on screen after $2" >&2; exit 1; }; }
# Hebrew and Yiddish lay the date picker out right to left and take the day first; English takes the month first.
add_past_date() {
  local year=$1 month=$2 day=$3 toggle_x=918
  [ "$lang" = en ] || toggle_x=$((1080 - toggle_x))
  step @past_add
  ui at "$toggle_x" 709 # the text input toggle has no text of its own
  sleep 1
  if [ "$lang" = en ]; then ui type "$month$day$year"; else ui type "$day$month$year"; fi
  sleep 0.5
  step @past_add
}

# The offer card on Today, not a setup step, leads to the past-periods dates; Save closes its card, and OK its window.
first_run() {
  step @welcome_start
  step @setup_continue
  snap minhag-setup
  step @setup_continue
  step @place_search_hint 1
  ui type Brooklyn
  sleep 3
  # City names are in English letters in every language.
  step "Brooklyn, NY"
  snap city-setup
  step @setup_continue
  step @setup_continue
  snap tour-offer
  step @offer_dismiss
  step @offer_past_add
  add_past_date 2026 11 18
  add_past_date 2026 10 20
  add_past_date 2026 09 21
  step @past_went 1
  step @past_save
  step @ok
}

# Saves the phone's screen as <screen>.png of this language's tour.
snap() { mv "$("$INSIDE" shot "tour-$lang-$1")" "$out/$1.png"; }

screens() {
  snap today
  step @tab_calendar 2.5
  snap calendar
  # Wednesday of the third week sits in the centre column, which is the same in both directions.
  expect @calendar_options "the calendar tab"
  ui at 540 1233
  sleep 2.5
  ui swipe 540 1300 540 500 600
  sleep 2
  expect @day_times "tapping the calendar cell"
  snap daycard
  ui at 540 150 # the scrim closes the sheet
  sleep 1.5
  expect @tab_zmanim "closing the day card"
  step @tab_zmanim 2.5
  snap zmanim
  step @tab_settings 2.5
  snap settings
  step @settings_minhag 2
  snap minhag
}

for lang in "$@"; do
  out=$TOUR_DIR/$lang
  rm -rf "$out"
  mkdir -p "$out"
  "$INSIDE" app reset "$lang"
  "$INSIDE" date "2026-12-14 10:00"
  sleep 4
  first_run
  screens
  echo "tour: $lang done"
done
echo "$TOUR_DIR"
