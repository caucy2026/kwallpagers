#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
[[ "${1:-}" == --replace ]] || { echo 'Usage: tools/rebuild-soft-heroines.sh --replace (replaces themes 22–30)' >&2; exit 1; }
export CLANG_MODULE_CACHE_PATH="${CLANG_MODULE_CACHE_PATH:-$ROOT/build/swift-cache}"
mkdir -p "$ROOT/build/soft-heroines"
for ID in {22..30}; do
  MASTER="$ROOT/build/soft-heroines/$ID.png"
  swift "$ROOT/tools/prepare-bright-master.swift" "$ROOT/artwork/soft-heroines-1.0.13/$ID/generated.png" "$MASTER"
  swift "$ROOT/tools/crop-wallpaper.swift" "$MASTER" "$ROOT/assets/set${ID}_d2.png" "$ROOT/assets/set${ID}_d0.png"
  sips --resampleHeightWidth 480 360 -s format jpeg -s formatOptions 88 "$MASTER" --out "$ROOT/assets/preview_set${ID}.jpg" >/dev/null
done
python3 "$ROOT/tools/verify-assets.py"
