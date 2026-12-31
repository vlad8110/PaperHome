#!/bin/bash
set -eu
cd "$(dirname "$0")"
ffmpeg -v error -y -i art.png -vf 'scale=1500:500:force_original_aspect_ratio=decrease:flags=lanczos,format=gray,pad=1920:2560:960-iw/2:680-ih/2:white' -frames:v 1 V-Circuit.png
