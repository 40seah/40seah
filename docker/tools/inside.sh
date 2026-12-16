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

listening() { (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }
booted() { [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && adb shell pm path android >/dev/null 2>&1; }

# Needs the lock held: picks the lowest even console port whose pair is free.
free_port() {
  local p
  for p in $(seq 5554 2 5584); do
    if ! listening "$p" && ! listening $((p + 1)); then echo "$p"; return; fi
  done
  echo "no free emulator port in 5554..5584" >&2
  return 1
}

emulator_start() {
  if [ ! -r /dev/kvm ]; then
    echo "KVM is missing: emulator commands need /dev/kvm"
    exit 1
  fi
  if [ -s "$SERIAL_FILE" ] && booted; then
    echo "emulator $ANDROID_SERIAL is already running"
    return
  fi
  [ -d "$ANDROID_HOME/${SYSTEM_IMAGE//;//}" ] || sdkmanager "$SYSTEM_IMAGE"
  if ! avdmanager list avd -c | grep -qx dev; then
    avdmanager create avd -n dev -k "$SYSTEM_IMAGE" -d pixel_7 <<<no
    # The default 800 MB data partition is too small to install the app, and 1.5 GB of RAM too little to run it.
    sed -i 's/^disk.dataPartition.size=.*/disk.dataPartition.size=4G/; s/^hw.ramSize=.*/hw.ramSize=2048M/' \
      "$ANDROID_AVD_HOME/dev.avd/config.ini"
  fi
  mkdir -p "$LOG_DIR"
  local port
  (
    flock 9
    port=$(free_port)
    # 9>&- stops the emulator inheriting the lock, which would block other worktrees while it runs.
    setsid emulator -avd dev -port "$port" -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot \
      -no-metrics >"$LOG_DIR/emulator.log" 2>&1 </dev/null 9>&- &
    echo "emulator-$port" >"$SERIAL_FILE"
    until listening "$port"; do sleep 1; done
  ) 9>/cache/emulator-ports.lock
  ANDROID_SERIAL=$(cat "$SERIAL_FILE"); export ANDROID_SERIAL
  local deadline=$((SECONDS + 180))
  until booted; do
    if [ $SECONDS -ge $deadline ]; then
      tail -n 20 "$LOG_DIR/emulator.log"
      exit 1
    fi
    sleep 2
  done
  echo "emulator $ANDROID_SERIAL is booted"
}

emulator_stop() {
  if [ -s "$SERIAL_FILE" ]; then
    adb emu kill >/dev/null 2>&1 || true
    while listening "$(cut -d- -f2 "$SERIAL_FILE")"; do sleep 1; done
  fi
  rm -f "$SERIAL_FILE"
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
    adb shell am start -n "$APP_ID/$APP_ID.android.MainActivity" >/dev/null
    ;;
  logcat) adb logcat --pid="$(adb shell pidof "$APP_ID" | tr -d '\r')" "$@" ;;
  selftest)
    shellcheck docker/dev.sh docker/tools/*.sh
    # Python exits 5 when no tests ran, so only run it once a test file exists.
    if compgen -G "docker/tools/test_*.py" >/dev/null; then
      python3 -m unittest discover -s docker/tools
    fi
    ;;
  *) echo "unknown command: $cmd" >&2; exit 2 ;;
esac
