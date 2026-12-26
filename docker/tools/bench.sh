#!/usr/bin/env bash
# bench.sh [scenario]: counts and times the app into $BENCH_DIR (docker/README.md) from outside, not with
# Macrobenchmark, which needs a test module and a profileable app: nothing is added to the app.
set -euo pipefail

WORKTREE=${WORKTREE:?run this through inside.sh}
BENCH_DIR=${BENCH_DIR:?run this through inside.sh}
APP_ID=${APP_ID:?run this through inside.sh}
ACTIVITY=${ACTIVITY:?run this through inside.sh}
INSIDE=$WORKTREE/docker/tools/inside.sh
BENCH_PY=$WORKTREE/docker/tools/bench.py
APKS=$WORKTREE/androidApp/build/outputs/apk
STARTS=10
RUNS=5
YEARS=10

# Positions are looked up once, before a measured stretch, so the stretch itself only taps and drags.
declare -A at
remember() {
  local query
  for query in "$@"; do
    for _ in 1 2 3 4 5; do at[$query]=$("$INSIDE" ui pos "$query" 2>/dev/null) && continue 2; sleep 1; done
    echo "bench: $query is not on screen" >&2
    exit 1
  done
}
tap() { [ -n "${at[$1]:-}" ] || remember "$1"; "$INSIDE" ui at "${at[$1]% *}" "${at[$1]#* }"; sleep 1.2; }
# drag <from x%> <from y%> <to x%> <to y%>, slowly enough that a pulled strip stays open.
drag() {
  "$INSIDE" ui swipe $(($1 * width / 100)) $(($2 * height / 100)) $(($3 * width / 100)) $(($4 * height / 100)) 800
  sleep 0.8
}
open_strip() { drag 50 12 50 35; }
close_strip() { drag 50 15 50 2; }
# The strip opens on most pulls, not all, so setup checks one before a stretch only drags.
pull_strip() {
  for _ in 1 2 3; do
    open_strip
    "$INSIDE" ui pos @go_to_date >/dev/null 2>&1 && return
  done
  echo "bench: the strip did not open" >&2
  exit 1
}
restart() {
  "$INSIDE" app restart
  sleep 3
  at=()
}

# signing <name>: a value of the debug signing config in androidApp/build.gradle.kts, the public debug key.
signing() { sed -n "s/.*$1 = \(file(\)\?\"\([^\"]*\)\".*/\2/p" "$WORKTREE/androidApp/build.gradle.kts"; }
build() {
  ./gradlew -q :androidApp:assembleDebug :androidApp:assembleRelease \
    -Pandroid.injected.signing.store.file="$WORKTREE/androidApp/$(signing storeFile)" \
    -Pandroid.injected.signing.store.password="$(signing storePassword)" \
    -Pandroid.injected.signing.key.alias="$(signing keyAlias)" \
    -Pandroid.injected.signing.key.password="$(signing keyPassword)"
}

install_build() {
  adb uninstall "$APP_ID" >/dev/null 2>&1 || true
  adb install "$APKS/$1/androidApp-$1.apk" >/dev/null
  # The app makes its database on first start; the history goes into that one, so it always has today's schema.
  "$INSIDE" app reset en
  restart
  adb shell am force-stop "$APP_ID"
  local db=/data/data/$APP_ID/databases/fortyseah.db owner label file
  owner=$(adb exec-out stat -c %u:%g "$db")
  label=$(adb exec-out stat -c %C "$db")
  rm -f "$BENCH_DIR"/history.db*
  for file in "$db" "$db-wal" "$db-shm"; do
    if adb shell test -e "$file"; then adb pull "$file" "$BENCH_DIR/history.db${file#"$db"}" >/dev/null; fi
  done
  python3 "$BENCH_PY" history "$BENCH_DIR/history.db" "$(adb exec-out date +%s)" $YEARS
  adb shell rm -f "$db-wal" "$db-shm"
  adb push "$BENCH_DIR/history.db" "$db" >/dev/null
  adb shell "chown $owner $db && chcon $label $db"
  # This phone was never set up: it asks where she is, shows What's new, which Back closes, then asks about reminders
  # and shows the tour.
  restart
  tap "Brooklyn, NY"
  remember "Drag handle" # the sheet is up: before that, Back would leave the app
  "$INSIDE" ui back
  sleep 1.2
  tap @setup_continue
  tap @skip
  adb shell am force-stop "$APP_ID"
}

# Each scenario: <name>_setup leaves the app ready, <name> is the stretch that is counted and timed.
tabs=(@tab_calendar @tab_zmanim @tab_settings @tab_today)
switchTabs_setup() { remember "${tabs[@]}"; }
switchTabs() { for tab in "${tabs[@]}"; do tap "$tab"; done; }
swipeMonths_setup() { tap @tab_calendar; }
swipeMonths() { for _ in 1 2 3; do drag 80 50 20 50; done; for _ in 1 2 3; do drag 20 50 80 50; done; }
pullDownCalendarStrip_setup() { tap @tab_calendar; pull_strip; close_strip; }
pullDownCalendarStrip() { for _ in 1 2 3; do open_strip; close_strip; done; }
toggleHebrewMonths_setup() { tap @tab_calendar; pull_strip; remember @calendar_hebrew @calendar_civil; }
toggleHebrewMonths() { for _ in 1 2 3; do tap @calendar_hebrew; tap @calendar_civil; done; }
searchAPlace_setup() { tap @tab_zmanim; pull_strip; tap @zmanim_other_city; tap @place_search_hint; }
searchAPlace() {
  for key in s a n ' ' j; do "$INSIDE" ui type "$key"; sleep 0.6; done
  "$INSIDE" ui back
}
aMinuteOnTheCalendar_setup() { tap @tab_calendar; }
aMinuteOnTheCalendar() { sleep 61; }
scenarios=(switchTabs swipeMonths pullDownCalendarStrip toggleHebrewMonths searchAPlace aMinuteOnTheCalendar)

# count <name> <command...>: counts the heavy methods' calls while the command runs.
count() {
  local name=$1 port counter
  shift
  # tcp:0 lets adb pick a free port, as every worktree shares one adb server and network (ADR 0052).
  port=$(adb forward tcp:0 jdwp:"$("$INSIDE" app pid)")
  python3 "$BENCH_PY" count "$port" "$BENCH_DIR/$name.counts.json" &
  counter=$!
  # A stretch that fails exits the script, which must not leave jdb attached or the shared port taken.
  # shellcheck disable=SC2064 # expanded now: the locals are gone when the trap runs
  trap "kill -TERM $counter 2>/dev/null; adb forward --remove tcp:$port" EXIT
  local ready=$BENCH_DIR/$name.counts.json.ready
  for _ in $(seq 60); do
    if [ -e "$ready" ] || ! kill -0 $counter 2>/dev/null; then break; fi
    sleep 0.5
  done
  if [ ! -e "$ready" ]; then
    wait $counter  # stops the run with the counter's own error when it has one
    echo "bench: jdb did not set its breakpoints in 30 s" >&2
    exit 1
  fi
  rm "$ready"
  "$@"
  sleep 2
  kill -TERM $counter 2>/dev/null || true  # gone already when a breakpoint failed; wait reports it
  wait $counter
  trap - EXIT
  adb forward --remove tcp:"$port"
}

count_runs() {
  install_build debug
  # -D holds the app until the debugger attaches, so the cold start is counted from its first call.
  adb shell am start -D -n "$ACTIVITY" >/dev/null
  sleep 2
  count coldStart sleep 10
  for s in "${scenarios[@]}"; do
    restart
    "${s}_setup"
    sleep 3  # lets the setup's own work finish, so only the stretch is counted
    count "$s" "$s"
  done
}

time_runs() {
  install_build release
  # One start lets the app install its baseline profile; then every build is timed compiled with it.
  "$INSIDE" app restart
  sleep 10
  adb shell cmd package compile -f -m speed-profile "$APP_ID" >/dev/null
  for _ in $(seq $STARTS); do
    adb shell am force-stop "$APP_ID"
    adb shell 'echo 3 > /proc/sys/vm/drop_caches'
    sleep 1
    adb shell am start -W -n "$ACTIVITY" | grep TotalTime >>"$BENCH_DIR/coldStart.times.txt"
    sleep 2
  done
  # A minute of no input draws almost nothing, so it is only counted.
  for s in "${scenarios[@]}"; do
    [ "$s" != aMinuteOnTheCalendar ] || continue
    for i in $(seq $RUNS); do
      restart
      "${s}_setup"
      sleep 1
      adb shell dumpsys gfxinfo "$APP_ID" reset >/dev/null
      "$s"
      sleep 1
      echo "iteration $i" >>"$BENCH_DIR/$s.frames.txt"
      adb exec-out dumpsys gfxinfo "$APP_ID" >>"$BENCH_DIR/$s.frames.txt"
    done
  done
}

if [ $# = 1 ]; then
  [[ " ${scenarios[*]} " == *" $1 "* ]] || { echo "bench: scenarios are ${scenarios[*]}" >&2; exit 2; }
  scenarios=("$1")
fi
rm -rf "$BENCH_DIR"
mkdir -p "$BENCH_DIR"
read -r width height < <(adb exec-out wm size | sed 's/.*: //; s/x/ /')
build
count_runs
time_runs
python3 "$BENCH_PY" report "$BENCH_DIR" | tee "$BENCH_DIR/report.txt"
