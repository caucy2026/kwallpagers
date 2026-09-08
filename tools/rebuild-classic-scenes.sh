#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
[[ "${1:-}" == --replace ]] || { echo 'Usage: tools/rebuild-classic-scenes.sh --replace (replaces themes 22–30)' >&2; exit 1; }
export CLANG_MODULE_CACHE_PATH="${CLANG_MODULE_CACHE_PATH:-$ROOT/build/swift-cache}"
mkdir -p "$ROOT/build/classic-scenes"
for ID in {22..30}; do
  MASTER="$ROOT/build/classic-scenes/$ID.png"
  SEAM=$(python3 -c 'import json,sys;print(next(j["source_seam_y"] for j in json.load(open(sys.argv[1])) if j["id"]==int(sys.argv[2])))' "$ROOT/artwork/classic-scenes-1.0.14/jobs.json" "$ID")
  swift "$ROOT/tools/prepare-bright-master.swift" "$ROOT/artwork/classic-scenes-1.0.14/$ID/generated.png" "$MASTER" "$SEAM"
  swift "$ROOT/tools/crop-wallpaper.swift" "$MASTER" "$ROOT/assets/set${ID}_d2.png" "$ROOT/assets/set${ID}_d0.png"
  sips --resampleHeightWidth 480 360 -s format jpeg -s formatOptions 88 "$MASTER" --out "$ROOT/assets/preview_set${ID}.jpg" >/dev/null
done
python3 "$ROOT/tools/verify-assets.py"
