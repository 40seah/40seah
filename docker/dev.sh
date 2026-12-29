#!/usr/bin/env bash
# Host entry point: every build and test command runs in the container, never on the host.
set -euo pipefail

here=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
WORKTREE=$(git -C "$here" rev-parse --show-toplevel)
REPO_ROOT=$(dirname "$(git -C "$here" rev-parse --path-format=absolute --git-common-dir)")
# Compose takes only lowercase letters, digits, "-" and "_" in a project name, so release-0.1.1 is release-0-1-1.
name=${WORKTREE##*/}
name=${name,,}
PROJECT=fortyseah-${name//[^a-z0-9_-]/-}
if [ "$PROJECT" = fortyseah-shared ]; then
  echo "Rename this worktree's folder: \"shared\" is the network container's project." >&2
  exit 2
fi
HOST_UID=$(id -u)
HOST_GID=$(id -g)
IMAGE_KEY=$(cat "$here/Dockerfile" "$here/tools/fetch.sh" | sha256sum | cut -d' ' -f1)-$HOST_UID-$HOST_GID
KVM_GID=$([ -e /dev/kvm ] && stat -c %g /dev/kvm || true)
export WORKTREE REPO_ROOT HOST_UID HOST_GID IMAGE_KEY KVM_GID

files=(-f "$here/compose.yaml")
# KVM_OFF=1 is a test hook that starts the container as if the host had no /dev/kvm.
[ -e /dev/kvm ] && [ -z "${KVM_OFF:-}" ] && files+=(-f "$here/compose.kvm.yaml")
compose() { docker compose "${files[@]}" "$@"; }
dev() { compose -p "$PROJECT" "$@"; }
shared() { compose -p fortyseah-shared --profile shared "$@"; }
running() { [ "$(docker inspect -f '{{.State.Running}}' "$1" 2>/dev/null)" = true ]; }

cmd=${1:-shell}
[ $# -gt 0 ] && shift
if [ "$cmd" = down ]; then
  dev down
  exit
fi

current=$(docker image inspect -f '{{index .Config.Labels "fortyseah.image-key"}}' fortyseah-dev:local 2>/dev/null || true)
if [ "$cmd" = image ] || [ "$current" != "$IMAGE_KEY" ]; then dev build dev; fi
# Another worktree may start the shared container first, and its fixed name makes ours fail.
if ! running fortyseah-net && ! shared up -d net; then
  for _ in $(seq 30); do
    if running fortyseah-net; then break; fi
    sleep 1
  done
  running fortyseah-net
fi
for volume in fortyseah-gradle fortyseah-sdk-images; do docker volume create "$volume" >/dev/null; done
# Compose recreates the container only when its image or settings changed, which also stops its emulator.
dev --progress quiet up -d dev

# CI's fifth Linux job, the relay's own tests, runs in the relay's container.
if [ "$cmd" = ci ]; then docker compose --progress quiet -f "$WORKTREE/relay/compose.yaml" run --rm test; fi

# A terminal only where the input is one: the pre-push hook's is not.
terminal=()
[ -t 0 ] || terminal=(-T)
case $cmd in
  up | image) ;;
  *) dev exec "${terminal[@]}" ${APP:+-e "APP=$APP"} dev "$here/tools/inside.sh" "$cmd" "$@" ;;
esac
