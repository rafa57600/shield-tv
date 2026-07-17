#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TUNNEL="$ROOT/third_party/blockads-android/tunnel"
OUT="$ROOT/android/app/libs/tunnel.aar"
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to the pinned Android NDK}"
mkdir -p "$(dirname "$OUT")"
cd "$TUNNEL"
go mod download
