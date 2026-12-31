#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p Ink-Collection
for file in sources/*.png;do
  ffmpeg -v error -y -i "$file" -vf 'scale=1560:520:force_original_aspect_ratio=decrease:flags=lanczos,format=gray,pad=1920:2560:960-iw/2:710-ih/2:white' -frames:v 1 "Ink-Collection/${file##*/}"
done
ffmpeg -v error -y -pattern_type glob -i "Ink-Collection/*.png" -vf "scale=2112:2816,crop=1920:576:96:496,scale=800:240,tile=1x5" -frames:v 1 Preview.png
zip -q -j Ink-Collection.zip Ink-Collection/*.png
