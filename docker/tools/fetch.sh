#!/usr/bin/env bash
# fetch.sh <zip> <sha256> <folder>: unpacks a pinned zip from Google's SDK repository into <folder>.
# sdkmanager installs only the newest revision of a package, so pinned packages come straight from the repository.
set -euo pipefail

zip=$(mktemp)
trap 'rm -f "$zip"' EXIT
curl -fsSL -o "$zip" "https://dl.google.com/android/repository/$1"
echo "$2  $zip" | sha256sum -c --quiet
mkdir -p "$3"
unzip -q "$zip" -d "$3"
