#!/usr/bin/env bash
# Runs inside the container; dev.sh passes the command and its arguments.
set -euo pipefail

cd "$WORKTREE"
APP_ID=app.fortyseah
# API 37.0 is listed, but its system server crash-loops under swiftshader, so this stays on 35.
SYSTEM_IMAGE="system-images;android-35;google_apis;x86_64"
SERIAL_FILE=/state/serial
LOG_DIR=$WORKTREE/build/docker/logs
# Every adb call, including Gradle's installDebug, targets this worktree's emulator.
if [ -s "$SERIAL_FILE" ]; then ANDROID_SERIAL=$(cat "$SERIAL_FILE"); export ANDROID_SERIAL; fi

# A server adb starts must not inherit the lock descriptors (8 and 9), or it holds them after we exit.
adb() { command adb "$@" 8>&- 9>&-; }
listening() { (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }
booted() { [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && adb shell pm path android >/dev/null 2>&1; }

# Needs the global lock held: picks the lowest even console port whose pair is free.
free_port() {
  local p
  for p in $(seq 5554 2 5584); do
    if ! listening "$p" && ! listening $((p + 1)); then echo "$p"; return; fi
  done
  echo "no free emulator port in 5554..5584" >&2
  return 1
}

PID_FILE=/state/emulator.pid

emulator_alive() { [ -s "$PID_FILE" ] && kill -0 "$(cat "$PID_FILE")" 2>/dev/null; }
emulator_forget() { rm -f "$SERIAL_FILE" "$PID_FILE"; }

# Kills this worktree's emulator by pid, so a stale serial never reaches another worktree's device.
emulator_stop() {
  if emulator_alive; then
    adb emu kill >/dev/null 2>&1 || true
    for _ in $(seq 30); do emulator_alive || break; sleep 1; done
    ! emulator_alive || kill -9 "$(cat "$PID_FILE")"
  fi
  emulator_forget
}

# Runs under the global lock, so two worktrees never download the image at once.
install_image() { [ -d "$ANDROID_HOME/${SYSTEM_IMAGE//;//}" ] || sdkmanager "$SYSTEM_IMAGE"; }

# Runs under the global lock: starts the emulator on a free port pair.
launch_emulator() {
  local port
  port=$(free_port)
  # 9>&- stops the emulator inheriting the lock, which would block other worktrees while it runs.
  setsid emulator -avd dev -port "$port" -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect \
    -no-snapshot -no-metrics >"$LOG_DIR/emulator.log" 2>&1 </dev/null 9>&- 8>&- &
  echo $! >"$PID_FILE"
  echo "emulator-$port" >"$SERIAL_FILE"
  for _ in $(seq 60); do
    listening "$port" && return
    emulator_alive || break
    sleep 1
  done
  return 1
}

emulator_start() {
  if [ ! -r /dev/kvm ]; then
    echo "KVM is missing: emulator commands need /dev/kvm"
    exit 1
  fi
  mkdir -p "$LOG_DIR"
  # One start at a time per worktree; a second call waits, then finds the emulator running.
  exec 8>/state/emulator.lock
  flock 8
  if [ -s "$SERIAL_FILE" ]; then ANDROID_SERIAL=$(cat "$SERIAL_FILE"); export ANDROID_SERIAL; fi
  if emulator_alive && booted; then
    echo "emulator $ANDROID_SERIAL is already running"
    return
  fi
  emulator_stop
  unset ANDROID_SERIAL
  # avdmanager needs the image on disk to create the phone.
  (flock 9; install_image) 9>/cache/emulator-ports.lock
  if ! avdmanager list avd -c | grep -qx dev; then
    avdmanager create avd -n dev -k "$SYSTEM_IMAGE" -d pixel_7 <<<no
    # The default 800 MB data partition is too small to install the app, and 1.5 GB of RAM too little to run it.
    sed -i 's/^disk.dataPartition.size=.*/disk.dataPartition.size=4G/; s/^hw.ramSize=.*/hw.ramSize=2048M/' \
      "$ANDROID_AVD_HOME/dev.avd/config.ini"
  fi
  if ! (flock 9; launch_emulator) 9>/cache/emulator-ports.lock; then
    tail -n 20 "$LOG_DIR/emulator.log"
    emulator_stop
    exit 1
  fi
  ANDROID_SERIAL=$(cat "$SERIAL_FILE"); export ANDROID_SERIAL
  local deadline=$((SECONDS + 180))
  until booted; do
    if [ $SECONDS -ge $deadline ] || ! emulator_alive; then
      tail -n 20 "$LOG_DIR/emulator.log"
      emulator_stop
      exit 1
    fi
    sleep 2
  done
  echo "emulator $ANDROID_SERIAL is booted"
}

PIN_FILE=/state/pin
SHOT_DIR=$WORKTREE/build/docker/shots
launch_app() { adb shell am start -n "$APP_ID/$APP_ID.android.MainActivity" >/dev/null; }

# Status bar as in store screenshots: the phone's own time, full battery and signal, no notifications.
demo_bar() {
  local d="am broadcast -a com.android.systemui.demo -e command"
  adb shell settings put global sysui_demo_allowed 1
  adb shell "
    $d enter
    $d clock -e hhmm $(adb shell date +%H%M | tr -d '\r')
    $d notifications -e visible false
    $d battery -e level 100 -e plugged false
    $d network -e wifi show -e level 4 -e fully true
    $d network -e mobile show -e level 4 -e datatype none -e fully true
    $d status -e location hide -e volume hide -e bluetooth hide -e alarm hide -e sync hide -e mute hide
  " >/dev/null
}

REC_FILE=/state/record
REC_DIR=$WORKTREE/build/docker/recordings

record_running() { [ -s "$REC_FILE" ] && kill -0 "$(cut -d' ' -f1 "$REC_FILE")" 2>/dev/null; }

record_start() {
  local name=${1:?usage: record start <name>}
  [[ $name =~ ^[A-Za-z0-9_-]+$ ]] || { echo "recording names use only letters, digits, _ and -" >&2; return 2; }
  if [ -s "$REC_FILE" ]; then
    record_running || echo "the phone ends a recording after 180 s, so it has already stopped" >&2
    echo "recording $(cut -d' ' -f2 "$REC_FILE") is open; run record stop to save it" >&2
    return 1
  fi
  mkdir -p "$REC_DIR"
  setsid adb shell screenrecord --bit-rate 8000000 "/sdcard/$name.mp4" </dev/null >/dev/null 2>&1 &
  echo "$! $name" >"$REC_FILE"
}

# SIGINT goes to the phone's recorder, which only finishes the file on it; the pattern spares other recorders.
record_stop() {
  if [ ! -s "$REC_FILE" ]; then
    echo "no recording is running" >&2
    return 1
  fi
  local pid name frames pulled=0
  read -r pid name <"$REC_FILE"
  record_running || echo "the recording had already ended (the phone stops at 180 s); saving what it kept" >&2
  adb shell pkill -INT -f "'^screenrecord .*/sdcard/$name.mp4'" || true
  for _ in $(seq 60); do kill -0 "$pid" 2>/dev/null || break; sleep 0.5; done
  rm -f "$REC_FILE"
  adb pull "/sdcard/$name.mp4" "$REC_DIR/$name.mp4" >/dev/null || pulled=1
  adb shell rm -f "/sdcard/$name.mp4"
  [ "$pulled" = 0 ] || return 1
  rm -rf "${REC_DIR:?}/$name"
  mkdir -p "$REC_DIR/$name"
  ffmpeg -loglevel error -y -i "$REC_DIR/$name.mp4" -vf fps=1 "$REC_DIR/$name/%03d.png" || true
  frames=$(find "$REC_DIR/$name" -name '*.png' | wc -l)
  if [ "$frames" = 0 ]; then
    echo "$name.mp4 is under a second long, so it has no frames" >&2
    return 1
  fi
  ffmpeg -loglevel error -y -i "$REC_DIR/$name.mp4" -vf "fps=1,scale=270:-1,tile=6x$(((frames + 5) / 6))" \
    -frames:v 1 "$REC_DIR/$name.png"
  echo "$REC_DIR/$name.mp4 ($frames frames, contact sheet $REC_DIR/$name.png)"
}

# A label is <label> in this worktree or <worktree>:<label> in another one.
tour_dir() {
  case $1 in
    *:*) echo "$REPO_ROOT/.worktree/${1%%:*}/build/docker/tour/${1#*:}" ;;
    *) echo "$WORKTREE/build/docker/tour/$1" ;;
  esac
}
tour_files() { find "$1" -name '*.png' -printf '%P\n' 2>/dev/null | LC_ALL=C sort; }

compare_tours() {
  local before after out rel dir
  before=$(tour_dir "${1:?usage: compare <before> <after>}")
  after=$(tour_dir "${2:?usage: compare <before> <after>}")
  for dir in "$before" "$after"; do
    [ -d "$dir" ] || { echo "no tour at $dir" >&2; return 1; }
  done
  out=$WORKTREE/build/docker/compare/${1//:/_}-${2//:/_}
  rm -rf "$out"
  mkdir -p "$out"
  tour_files "$before" >"$out/before.lst"
  tour_files "$after" >"$out/after.lst"
  : >"$out/missing.txt"
  while read -r rel; do
    # hstack needs equal heights, so a pair that differs is listed instead of aborting the run.
    ffmpeg -nostdin -loglevel error -y -i "$before/$rel" -i "$after/$rel" \
      -filter_complex '[0]pad=iw+24:ih:0:0:white[l];[l][1]hstack' "$out/${rel//\//-}" ||
      { rm -f "$out/${rel//\//-}"; echo "cannot join, sizes differ: $rel" >>"$out/missing.txt"; }
  done < <(LC_ALL=C comm -12 "$out/before.lst" "$out/after.lst")
  LC_ALL=C comm -23 "$out/before.lst" "$out/after.lst" | sed "s|^|only in $1: |" >>"$out/missing.txt"
  LC_ALL=C comm -13 "$out/before.lst" "$out/after.lst" | sed "s|^|only in $2: |" >>"$out/missing.txt"
  rm "$out/before.lst" "$out/after.lst"
  echo "$out"
}

ui_unlock() {
  adb shell input keyevent KEYCODE_WAKEUP
  adb shell wm dismiss-keyguard
  if [ -s "$PIN_FILE" ]; then
    sleep 1
    adb shell input text "$(cat "$PIN_FILE")"
    adb shell input keyevent KEYCODE_ENTER
  fi
}

# Sets the phone's clock (toybox date wants MMDDhhmmYYYY.ss) and restarts the app on it.
set_date() {
  [[ ${1:-} =~ ^([0-9]{4})-([0-9]{2})-([0-9]{2})\ ([0-9]{2}):([0-9]{2})$ ]] || {
    echo 'usage: date "YYYY-MM-DD HH:MM"' >&2
    return 2
  }
  adb root >/dev/null
  adb wait-for-device
  adb shell settings put global auto_time 0
  adb shell date "${BASH_REMATCH[2]}${BASH_REMATCH[3]}${BASH_REMATCH[4]}${BASH_REMATCH[5]}${BASH_REMATCH[1]}.00" >/dev/null
  adb shell am force-stop "$APP_ID"
  launch_app
}

cmd=${1:?usage: inside.sh <command> [args]}
shift

case $cmd in
  gradle) ./gradlew "$@" ;;
  quick) ./gradlew quick "$@" ;;
  ci) ./gradlew check :androidApp:assembleDebug "$@" ;;
  screenshots) ./gradlew :ui:jvmTest "$@" && echo "Images are in ui/build/screenshots/" ;;
  emulator)
    case ${1:-} in
      start) emulator_start ;;
      stop) emulator_stop ;;
      wipe) emulator_stop; avdmanager delete avd -n dev 2>/dev/null || true ;;
      *) echo "usage: emulator start|stop|wipe" >&2; exit 2 ;;
    esac
    ;;
  install)
    ./gradlew :androidApp:installDebug "$@"
    launch_app
    ;;
  logcat) adb logcat --pid="$(adb shell pidof "$APP_ID" | tr -d '\r')" "$@" ;;
  ui)
    sub=${1:-}
    shift $(($# > 0))
    case $sub in
      ls | tap | pos | type) python3 "$WORKTREE/docker/tools/ui.py" "$sub" "$@" ;;
      at) adb shell input tap "$@" ;;
      swipe) adb shell input swipe "$@" ;;
      back) adb shell input keyevent KEYCODE_BACK ;;
      home) adb shell input keyevent KEYCODE_HOME ;;
      lock) adb shell input keyevent KEYCODE_SLEEP ;;
      unlock) ui_unlock ;;
      *) echo "usage: ui ls|tap|pos|type|at|swipe|back|home|lock|unlock" >&2; exit 2 ;;
    esac
    ;;
  phone)
    case ${1:-}:${2:-} in
      pin:on) adb shell locksettings set-pin 1234 && echo 1234 >"$PIN_FILE" ;;
      pin:off) adb shell locksettings clear --old 1234 && rm -f "$PIN_FILE" ;;
      lockscreen:all) adb shell settings put secure lock_screen_show_notifications 1
        adb shell settings put secure lock_screen_allow_private_notifications 1 ;;
      lockscreen:private) adb shell settings put secure lock_screen_show_notifications 1
        adb shell settings put secure lock_screen_allow_private_notifications 0 ;;
      lockscreen:hidden) adb shell settings put secure lock_screen_show_notifications 0 ;;
      *) echo "usage: phone pin on|off | phone lockscreen all|private|hidden" >&2; exit 2 ;;
    esac
    ;;
  record)
    sub=${1:-}
    shift $(($# > 0))
    case $sub in
      start) record_start "$@" ;;
      stop) record_stop ;;
      *) echo "usage: record start <name> | record stop" >&2; exit 2 ;;
    esac
    ;;
  compare) compare_tours "$@" ;;
  app)
    case ${1:-}:${2:-} in
      reset:en | reset:he | reset:yi)
        adb shell pm clear "$APP_ID" >/dev/null
        adb shell cmd locale set-app-locales "$APP_ID" --locales "$2" >/dev/null
        adb shell pm grant "$APP_ID" android.permission.POST_NOTIFICATIONS ;;
      *) echo "usage: app reset en|he|yi" >&2; exit 2 ;;
    esac
    ;;
  tour) TOUR_DIR=$(tour_dir "${1:-}") "$WORKTREE/docker/tools/tour.sh" "$@" ;;
  date) set_date "${1:-}" ;;
  shot)
    name=${1:?usage: shot <name>}
    mkdir -p "$SHOT_DIR"
    demo_bar
    sleep 1
    adb exec-out screencap -p >"$SHOT_DIR/$name.png"
    echo "$SHOT_DIR/$name.png"
    ;;
  selftest)
    shellcheck docker/dev.sh docker/tools/*.sh
    # Python exits 5 when no tests ran, so only run it once a test file exists.
    if compgen -G "docker/tools/test_*.py" >/dev/null; then
      python3 -m unittest discover -s docker/tools
    fi
    ;;
  *) echo "unknown command: $cmd" >&2; exit 2 ;;
esac
