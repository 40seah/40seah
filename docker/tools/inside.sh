#!/usr/bin/env bash
# Runs inside the container; dev.sh passes the command and its arguments.
set -euo pipefail

cd "$WORKTREE"
cmd=${1:?usage: inside.sh <command> [args]}
shift

case $cmd in
  gradle) ./gradlew "$@" ;;
  quick) ./gradlew quick "$@" ;;
  ci) ./gradlew check :androidApp:assembleDebug "$@" ;;
  screenshots) ./gradlew :ui:jvmTest "$@" && echo "Images are in ui/build/screenshots/" ;;
  selftest)
    shellcheck docker/dev.sh docker/tools/*.sh
    # Python exits 5 when no tests ran, so only run it once a test file exists.
    if compgen -G "docker/tools/test_*.py" >/dev/null; then
      python3 -m unittest discover -s docker/tools
    fi
    ;;
  *) echo "unknown command: $cmd" >&2; exit 2 ;;
esac
