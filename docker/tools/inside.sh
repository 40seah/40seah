#!/usr/bin/env bash
# Runs inside the container; dev.sh passes the command and its arguments.
set -euo pipefail

cd "$WORKTREE"
# The app that install and the phone commands work on: 40seah, or with APP=zmanim the zmanim app.
case ${APP:-40seah} in
  40seah) APP_ID=app.fortyseah APP_MODULE=androidApp ;;
  zmanim) APP_ID=app.fortyseah.zmanim APP_MODULE=zmanimApp ;;
  *) echo "APP is 40seah or zmanim, not $APP" >&2; exit 2 ;;
esac
export APP_ID
PIN=1234
# compose.yaml mounts /run/phone as a tmpfs, so these files go with the container's emulator.
SERIAL_FILE=/run/phone/serial
PID_FILE=/run/phone/emulator.pid
REC_FILE=/run/phone/record
VIEW_FILE=/run/phone/view
VIEW_PASSWD=/run/phone/view.passwd
PIN_FILE=/state/pin
out_dir() { echo "${2:-$WORKTREE}/build/docker/$1"; }
LOG_DIR=$(out_dir logs)
SHOT_DIR=$(out_dir shots)
REC_DIR=$(out_dir recordings)

usage() { echo "usage: $*" >&2; exit 2; }
# Names become file names and part of a phone shell command, so only these characters pass.
check_name() { [[ $1 =~ ^[A-Za-z0-9_-]+$ ]] || usage "$2 (names use only letters, digits, _ and -)"; }

# A server adb starts must not inherit the lock descriptors (8 and 9), or it holds them after we exit.
adb() { command adb "$@" 8>&- 9>&-; }
listening() { (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }
booted() { [ "$(adb exec-out getprop sys.boot_completed 2>/dev/null)" = 1 ] && adb shell pm path android >/dev/null 2>&1; }
# Every worktree takes this lock to pick emulator ports and to install the system image.
with_port_lock() { (flock 9; "$@") 9>/cache/emulator-ports.lock; }

# `./gradlew` for a full run, one at a time over every worktree: several at once used up the machine's memory.
full_run() {
  (
    flock -n 9 || { echo "Waiting for the full run of another worktree to end" >&2; flock 9; }
    ./gradlew "$@" 9>&-
  ) 9>/cache/full-run.lock
}

# Needs the global lock held: picks the lowest even console port whose pair is free.
free_port() {
  local p
  for p in $(seq 5554 2 5584); do
    if ! listening "$p" && ! listening $((p + 1)); then echo "$p"; return; fi
  done
  echo "no free emulator port in 5554..5584" >&2
  return 1
}

# Starts "$@" in its own session, writing to $LOG_DIR/<log>.log, with $! its pid. 8>&- 9>&- keep the locks out of
# it, which would otherwise block other worktrees while it runs.
spawn() {
  local log=$1
  shift
  setsid "$@" >"$LOG_DIR/$log.log" 2>&1 </dev/null 8>&- 9>&- &
}

emulator_alive() { [ -s "$PID_FILE" ] && kill -0 "$(cat "$PID_FILE")" 2>/dev/null; }

# Every adb call, Gradle's installDebug included, then targets this worktree's emulator and no other.
need_phone() {
  emulator_alive || { echo "no emulator in this worktree: run docker/dev.sh emulator start" >&2; exit 1; }
  ANDROID_SERIAL=$(cat "$SERIAL_FILE")
  export ANDROID_SERIAL
}

# Kills this worktree's emulator by pid, so a stale serial never reaches another worktree's device.
emulator_stop() {
  if emulator_alive; then
    need_phone
    adb emu kill >/dev/null 2>&1 || true
    for _ in $(seq 30); do emulator_alive || break; sleep 1; done
    ! emulator_alive || kill -9 "$(cat "$PID_FILE")"
  fi
  view_stop
  # The emulator's own locks name its pid, which a process in a new container can reuse.
  rm -f "$SERIAL_FILE" "$PID_FILE" "$REC_FILE" "$ANDROID_AVD_HOME"/dev.avd/*.lock
}

# view_alive any|all: whether any, or every one, of the view's processes still runs.
view_alive() {
  local pid pids=() up=0
  [ -s "$VIEW_FILE" ] && read -ra pids <"$VIEW_FILE"
  for pid in "${pids[@]}"; do
    if kill -0 "$pid" 2>/dev/null; then up=$((up + 1)); fi
  done
  if [ "$1" = any ]; then [ "$up" -gt 0 ]; else [ "${#pids[@]}" -gt 0 ] && [ "$up" = "${#pids[@]}" ]; fi
}

# Each piece leads its own session, so killing its group also ends websockify's and scrcpy's children.
view_stop() {
  local pid pids=() signal
  [ -s "$VIEW_FILE" ] && read -ra pids <"$VIEW_FILE"
  for signal in TERM KILL; do
    for pid in "${pids[@]}"; do kill "-$signal" -- "-$pid" 2>/dev/null || true; done
    for _ in $(seq 10); do view_alive any || break; sleep 0.5; done
  done
  rm -f "$VIEW_FILE" "$VIEW_PASSWD"
}

# scrcpy mirrors the phone onto a virtual display that x11vnc and noVNC serve at the shared network's address.
# Worktrees share that network, so emulator port 5554 + 2n (n < 16) gets display 60 + n and its own ports.
view_start() {
  local n=$(((${ANDROID_SERIAL#emulator-} - 5554) / 2)) pids=() password web address
  local display=$((60 + n)) vnc=$((5960 + n)) tunnel=$((27200 + 10 * n))
  web=$((6080 + n))
  view_stop
  mkdir -p "$LOG_DIR"
  # A new password each time, carried in the address, keeps out other containers and other pages in the browser.
  password=$(od -An -N4 -tx1 /dev/urandom | tr -d ' \n')
  x11vnc -storepasswd "$password" "$VIEW_PASSWD" >/dev/null 2>&1
  # The Pixel 7's 1080 x 2400 at 1100 pixels high; scrcpy's window is given the same size to fill the display.
  spawn view-xvfb Xvfb ":$display" -screen 0 495x1100x24 -nolisten tcp
  pids+=($!)
  for _ in $(seq 20); do [ -S "/tmp/.X11-unix/X$display" ] && break; sleep 0.25; done
  spawn view-scrcpy env DISPLAY=":$display" scrcpy --no-audio --max-size 1100 --window-x 0 --window-y 0 \
    --window-width 495 --window-height 1100 --window-borderless --render-driver=software \
    --port "$tunnel:$((tunnel + 9))"
  pids+=($!)
  spawn view-x11vnc x11vnc -display ":$display" -rfbport "$vnc" -localhost -forever -shared \
    -rfbauth "$VIEW_PASSWD" -quiet
  pids+=($!)
  spawn view-web websockify --web /usr/share/novnc "0.0.0.0:$web" "localhost:$vnc"
  pids+=($!)
  echo "${pids[*]}" >"$VIEW_FILE"
  for _ in $(seq 20); do listening "$vnc" && listening "$web" && break; sleep 0.5; done
  # scrcpy fails, when it does, a moment after the ports are up.
  sleep 2
  if ! listening "$vnc" || ! listening "$web" || ! view_alive all; then
    tail -n 5 "$LOG_DIR"/view-*.log
    view_stop
    return 1
  fi
  address=$(hostname -I | tr ' ' '\n' | grep -m1 '\.')
  echo "http://$address:$web/vnc.html?autoconnect=1&resize=scale&reconnect=1&password=$password"
}

emulator_fail() {
  tail -n 20 "$LOG_DIR/emulator.log"
  emulator_stop
  exit 1
}

# Runs under the global lock; the stamp names the pinned zip, so an image of another revision is replaced.
install_image() {
  local dir=$ANDROID_HOME/${SYSTEM_IMAGE//;//}
  [ "$(cat "$dir/pinned" 2>/dev/null)" != "$SYSTEM_IMAGE_SHA256" ] || return 0
  rm -rf "$dir"
  fetch.sh "$SYSTEM_IMAGE_ZIP" "$SYSTEM_IMAGE_SHA256" "${dir%/*}"
  echo "$SYSTEM_IMAGE_SHA256" >"$dir/pinned"
}

# Runs under the global lock: starts the emulator on a free port pair.
launch_emulator() {
  local port
  port=$(free_port)
  spawn emulator emulator -avd dev -port "$port" -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect \
    -no-snapshot -no-metrics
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
  exec 8>/run/phone/emulator.lock
  flock 8
  if emulator_alive; then
    need_phone
    if booted; then
      echo "emulator $ANDROID_SERIAL is already running"
      return
    fi
  fi
  emulator_stop
  # avdmanager needs the image on disk to create the phone.
  with_port_lock install_image
  if ! avdmanager list avd -c | grep -qx dev; then
    avdmanager create avd -n dev -k "$SYSTEM_IMAGE" -d pixel_7 <<<no
    # The default 800 MB data partition is too small to install the app, and 1.5 GB of RAM too little to run it.
    sed -i 's/^disk.dataPartition.size=.*/disk.dataPartition.size=4G/; s/^hw.ramSize=.*/hw.ramSize=2048M/' \
      "$ANDROID_AVD_HOME/dev.avd/config.ini"
  fi
  with_port_lock launch_emulator || emulator_fail
  need_phone
  local deadline=$((SECONDS + 180))
  until booted; do
    if [ $SECONDS -ge $deadline ] || ! emulator_alive; then emulator_fail; fi
    sleep 2
  done
  echo "emulator $ANDROID_SERIAL is booted"
}

# The activity its icon opens, which with 40seah is another for each icon she can pick (ADR 0167).
app_activity() { adb exec-out cmd package resolve-activity --brief -c android.intent.category.LAUNCHER "$APP_ID" | tail -1; }
launch_app() { adb shell am start -W -n "$(app_activity)" >/dev/null; }
restart_app() {
  adb shell am force-stop "$APP_ID"
  launch_app
}
app_pid() { adb exec-out pidof "$APP_ID"; }
as_root() {
  adb root >/dev/null
  adb wait-for-device
}

# Status bar as in store screenshots: the phone's own time, full battery and signal, no notifications.
demo_bar() {
  local d="am broadcast -a com.android.systemui.demo -e command"
  adb shell settings put global sysui_demo_allowed 1
  adb shell "
    $d enter
    $d clock -e hhmm $(adb exec-out date +%H%M)
    $d notifications -e visible false
    $d battery -e level 100 -e plugged false
    $d network -e wifi show -e level 4 -e fully true
    $d network -e mobile show -e level 4 -e datatype none -e fully true
    $d status -e location hide -e volume hide -e bluetooth hide -e alarm hide -e sync hide -e mute hide
  " >/dev/null
}

take_shot() {
  check_name "${1:-}" "shot <name>"
  mkdir -p "$SHOT_DIR"
  demo_bar
  sleep 1
  adb exec-out screencap -p >"$SHOT_DIR/$1.png"
  echo "$SHOT_DIR/$1.png"
}

record_running() { [ -s "$REC_FILE" ] && kill -0 "$(cut -d' ' -f1 "$REC_FILE")" 2>/dev/null; }

record_start() {
  local name=${1:-}
  check_name "$name" "record start <name>"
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

# <worktree> is the folder name of any checkout of this repository, the main one included.
worktree_root() {
  local key path
  while read -r key path; do
    [ "$key" = worktree ] && [ "${path##*/}" = "$1" ] && { echo "$path"; return; }
  done < <(git worktree list --porcelain)
  echo "no checkout named $1 in git worktree list" >&2
  return 1
}

# A label is <label> in this worktree or <worktree>:<label> in another checkout.
tour_dir() {
  local root=$WORKTREE
  [[ $1 != *:* ]] || root=$(worktree_root "${1%%:*}") || return 1
  out_dir "tour/${1#*:}" "$root"
}
tour_files() { find "$1" -name '*.png' -printf '%P\n' 2>/dev/null | LC_ALL=C sort; }

tour_run() {
  local usage="tour <label> [--lang en|he|yi]" dir
  check_name "${1:-}" "$usage"
  [ $# = 1 ] || [[ $#:$2:${3:-} =~ ^3:--lang:(en|he|yi)$ ]] || usage "$usage"
  dir=$(tour_dir "$1")
  if [ $# = 3 ]; then set -- "$3"; else set -- en he yi; fi
  TOUR_DIR=$dir "$WORKTREE/docker/tools/tour.sh" "$@"
}

bench_run() {
  local usage="bench <label> [scenario]"
  check_name "${1:-}" "$usage"
  [ $# -le 2 ] || usage "$usage"
  as_root
  BENCH_DIR=$(out_dir "bench/$1") "$WORKTREE/docker/tools/bench.sh" "${@:2}"
}

compare_tours() {
  local usage="compare <before> <after>" label dir dirs=() out rel
  [ $# = 2 ] || usage "$usage"
  for label in "$@"; do
    check_name "${label#*:}" "$usage"
    dir=$(tour_dir "$label")
    [ -d "$dir" ] || { echo "no tour at $dir" >&2; return 1; }
    dirs+=("$dir")
  done
  out=$(out_dir "compare/${1//:/_}-${2//:/_}")
  rm -rf "$out"
  mkdir -p "$out"
  tour_files "${dirs[0]}" >"$out/before.lst"
  tour_files "${dirs[1]}" >"$out/after.lst"
  : >"$out/missing.txt"
  while read -r rel; do
    # hstack needs equal heights, so a pair that differs is listed instead of aborting the run.
    ffmpeg -nostdin -loglevel error -y -i "${dirs[0]}/$rel" -i "${dirs[1]}/$rel" \
      -filter_complex '[0]pad=iw+24:ih:0:0:white[l];[l][1]hstack' "$out/${rel//\//-}" ||
      { rm -f "$out/${rel//\//-}"; echo "cannot join, sizes differ: $rel" >>"$out/missing.txt"; }
  done < <(LC_ALL=C comm -12 "$out/before.lst" "$out/after.lst")
  # comm -3 indents the screens found only in <after> with a tab.
  LC_ALL=C comm -3 "$out/before.lst" "$out/after.lst" |
    sed "s|^\t|only in $2: |; t; s|^|only in $1: |" >>"$out/missing.txt"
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

# Sets the phone's clock (toybox date wants MMDDhhmmYYYY.ss).
set_date() {
  [[ ${1:-} =~ ^([0-9]{4})-([0-9]{2})-([0-9]{2})\ ([0-9]{2}):([0-9]{2})$ ]] || usage 'date "YYYY-MM-DD HH:MM"'
  as_root
  adb shell settings put global auto_time 0
  adb shell date "${BASH_REMATCH[2]}${BASH_REMATCH[3]}${BASH_REMATCH[4]}${BASH_REMATCH[5]}${BASH_REMATCH[1]}.00" >/dev/null
}

# The tests that need a phone, on a morning of :testkit's sample histories, a Sunday.
device_tests() {
  set_date "2026-12-06 13:00"
  ./gradlew :data:connectedAndroidDeviceTest :shell:connectedAndroidDeviceTest \
    :androidApp:connectedDebugAndroidTest :zmanimApp:connectedDebugAndroidTest "$@"
}

# phone_lockscreen <show notifications> <show their text>, each 1 or 0.
phone_lockscreen() {
  adb shell "settings put secure lock_screen_show_notifications $1
    settings put secure lock_screen_allow_private_notifications $2"
}

cmd=${1:-shell}
shift $(($# > 0))

case $cmd in
  install | devicetest | logcat | ui | phone | date | shot | record | app | tour | bench) need_phone ;;
esac

case $cmd in
  shell) exec bash "$@" ;;
  gradle) ./gradlew "$@" ;;
  quick) full_run quick "$@" ;;
  # The four Linux jobs of CI together (.github/workflows/ci.yml): JVM, each Android app and iOS code. The comparison with
  # KosherJava runs in full, as CI has it when zmanim code changes, which is also when it runs again here.
  ci) FORTYSEAH_ORACLE=full full_run quick :desktopApp:check :androidApp:check :androidApp:assembleDebug :zmanimApp:check \
    :zmanimApp:assembleDebug compileKotlinIosSimulatorArm64 compileTestKotlinIosSimulatorArm64 --continue "$@" ;;
  screenshots)
    # Every module with screens, found by its composeResources folder. Options go first, as --tests would bind to the
    # last module's task alone; to draw some tests, use `gradle :<module>:jvmTest --tests ...`. Each task is run anew:
    # Gradle does not keep the images, so one it finds already done would leave none, or old ones.
    mapfile -t drawn < <(for d in */src/commonMain/composeResources; do printf '%s\n' ":${d%%/*}:jvmTest" --rerun; done)
    full_run "$@" "${drawn[@]}" && echo "Images are in each module's build/screenshots/" ;;
  emulator)
    case ${1:-} in
      start) emulator_start ;;
      stop) emulator_stop ;;
      wipe) emulator_stop; avdmanager delete avd -n dev 2>/dev/null || true ;;
      *) usage "emulator start|stop|wipe" ;;
    esac
    ;;
  install)
    ./gradlew ":$APP_MODULE:installDebug" "$@"
    launch_app
    ;;
  devicetest) device_tests "$@" ;;
  logcat) adb logcat --pid="$(app_pid)" "$@" ;;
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
      *) usage "ui ls|tap|pos|type|at|swipe|back|home|lock|unlock" ;;
    esac
    ;;
  phone)
    case ${1:-}:${2:-} in
      pin:on) adb shell locksettings set-pin "$PIN" && echo "$PIN" >"$PIN_FILE" ;;
      pin:off) adb shell locksettings clear --old "$PIN" && rm -f "$PIN_FILE" ;;
      lockscreen:all) phone_lockscreen 1 1 ;;
      lockscreen:private) phone_lockscreen 1 0 ;;
      lockscreen:hidden) phone_lockscreen 0 0 ;;
      *) usage "phone pin on|off | phone lockscreen all|private|hidden" ;;
    esac
    ;;
  record)
    case ${1:-} in
      start) record_start "${2:-}" ;;
      stop) record_stop ;;
      *) usage "record start <name> | record stop" ;;
    esac
    ;;
  compare) compare_tours "$@" ;;
  app)
    case ${1:-}:${2:-} in
      reset:en | reset:he | reset:yi)
        adb shell pm clear "$APP_ID" >/dev/null
        adb shell cmd locale set-app-locales "$APP_ID" --locales "$2" >/dev/null
        adb shell pm grant "$APP_ID" android.permission.POST_NOTIFICATIONS ;;
      restart:) restart_app ;;
      pid:) app_pid ;;
      activity:) app_activity ;;
      *) usage "app reset en|he|yi | app restart | app pid | app activity" ;;
    esac
    ;;
  tour) tour_run "$@" ;;
  bench) bench_run "$@" ;;
  view)
    case ${1:-start} in
      start) need_phone; view_start ;;
      stop) view_stop ;;
      *) usage "view [stop]" ;;
    esac
    ;;
  date) set_date "${1:-}" && restart_app ;;
  shot) take_shot "${1:-}" ;;
  selftest)
    shellcheck docker/dev.sh docker/tools/*.sh
    # Python exits 5 when no tests ran, so only run it once a test file exists.
    if compgen -G "docker/tools/test_*.py" >/dev/null; then
      python3 -m unittest discover -s docker/tools
    fi
    ;;
  *) usage "docker/dev.sh <command> [args], with the commands listed in docker/README.md" ;;
esac
