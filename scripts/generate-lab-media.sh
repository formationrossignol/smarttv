#!/usr/bin/env bash
# Original synthetic, silent video fixture. No external media or audio.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
out="$root/app/src/main/assets/lab-v1"
mkdir -p "$out"
ffmpeg -hide_banner -loglevel error -y -f lavfi -i testsrc2=size=480x270:rate=24 -t 6 -an \
  -c:v libx264 -preset fast -crf 30 -pix_fmt yuv420p -g 48 -keyint_min 48 -sc_threshold 0 \
  -f dash -seg_duration 2 -use_template 1 -use_timeline 0 -hls_playlist 1 "$out/manifest.mpd"
python3 - "$out/media_0.m3u8" <<'PY'
from pathlib import Path
import sys
p=Path(sys.argv[1])
p.write_text(''.join(line for line in p.read_text().splitlines(keepends=True) if not line.startswith('#EXT-X-PROGRAM-DATE-TIME:')))
master=p.with_name("master.m3u8")
master.write_text(master.read_text().rstrip()+"\n")
PY
