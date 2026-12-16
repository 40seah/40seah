#!/usr/bin/env bash
# Host entry point: every build and test command runs in the container, never on the host.
set -euo pipefail

here=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
WORKTREE=$(git -C "$here" rev-parse --show-toplevel)
REPO_ROOT=$(dirname "$(git -C "$here" rev-parse --path-format=absolute --git-common-dir)")
WORKTREE_NAME=$(basename "$WORKTREE")
HOST_UID=$(id -u)
HOST_GID=$(id -g)
IMAGE_KEY=$(sha256sum "$here/Dockerfile" | cut -d' ' -f1)-$HOST_UID-$HOST_GID
KVM_GID=$([ -e /dev/kvm ] && stat -c %g /dev/kvm || true)
export WORKTREE WORKTREE_NAME REPO_ROOT HOST_UID HOST_GID IMAGE_KEY KVM_GID

files=(-f "$here/compose.yaml")
# KVM_OFF=1 is a test hook that starts the container as if the host had no /dev/kvm.
[ -e /dev/kvm ] && [ -z "${KVM_OFF:-}" ] && files+=(-f "$here/compose.kvm.yaml")
compose() { docker compose "${files[@]}" "$@"; }
dev() { compose -p "fortyseah-$WORKTREE_NAME" "$@"; }
shared() { compose -p fortyseah-shared --profile shared "$@"; }
running() { [ "$(docker inspect -f '{{.State.Running}}' "$1" 2>/dev/null)" = true ]; }

build_image() { dev build dev; }

cmd=${1:-shell}
[ $# -gt 0 ] && shift
if [ "$cmd" = image ]; then
  build_image
  exit
fi

current=$(docker image inspect -f '{{index .Config.Labels "fortyseah.image-key"}}' fortyseah-dev:local 2>/dev/null || true)
# A rebuilt image needs a fresh container, or this one keeps running the old one.
if [ "$current" != "$IMAGE_KEY" ]; then
  build_image
  dev rm -sf dev
fi
# Another worktree may start the shared container first, and its fixed name makes ours fail.
if ! running fortyseah-net && ! shared up -d net; then
  for _ in $(seq 30); do
    if running fortyseah-net; then break; fi
    sleep 1
  done
  running fortyseah-net
fi
running "fortyseah-$WORKTREE_NAME-dev-1" || dev up -d dev

case $cmd in
  up) ;;
  down) dev down ;;
  shell) dev exec -w "$WORKTREE" dev bash "$@" ;;
  *) dev exec -w "$WORKTREE" dev "$here/tools/inside.sh" "$cmd" "$@" ;;
esac
