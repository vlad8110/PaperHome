#!/bin/bash
# Project the tablet's 1.1x Android wallpaper zoom before checking the artwork.
set -eu
cd "$(dirname "$0")/../wallpapers"
test "$(find Ink-Collection -name '*.png'|wc -l)" -eq 5
for f in Ink-Collection/*.png;do
    [[ "$(ffprobe -v error -show_entries stream=width,height -of csv=p=0 "$f")" = "1920,2560" ]]
    ffmpeg -v error -i "$f" -vf 'scale=2112:2816,crop=1920:2560' -f rawvideo -pix_fmt gray - | python3 -c '
import sys
data=sys.stdin.buffer.read()
assert len(data)==1920*2560
rows=[i for i in range(2560) if min(data[i*1920:(i+1)*1920])<210]
cols=[i for i in range(1920) if min(data[i::1920])<210]
print(sys.argv[1],cols[0],rows[0],cols[-1],rows[-1])
assert 390<rows[0]<570 and 765<rows[-1]<935,"keep the clock and widgets clear"
assert 55<cols[0]<215 and 1705<cols[-1]<1865, "use the full header width"
' "$f"
done
