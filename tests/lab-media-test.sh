#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root/app/src/main/assets/lab-v1"
for manifest in master.m3u8 manifest.mpd; do
  # Only bundled local, silent fixture. Reject remote references before ffmpeg.
  if grep -Eq 'https?://[^"]+\.(m4s|m3u8|mp4)' "$manifest" media_0.m3u8; then exit 1; fi
  probe="$(ffprobe -v error -show_entries stream=codec_type,codec_name,width,height -of json "$manifest")"
  python3 -c 'import json,sys; v=json.loads(sys.argv[1])["streams"]; assert len(v)==1 and v[0]["codec_type"]=="video" and v[0]["codec_name"]=="h264" and v[0]["width"]==480 and v[0]["height"]==270, v' "$probe"
  # Decode all frames without rendering or producing audio.
  ffmpeg -v error -xerror -i "$manifest" -map 0:v:0 -an -f null -
  frames="$(ffprobe -v error -select_streams v:0 -count_frames -show_entries stream=nb_read_frames -of csv=p=0 "$manifest" | head -1)"
  [[ "$frames" == 144 ]]
  echo "$manifest: 144 silent video frames decoded"
done
