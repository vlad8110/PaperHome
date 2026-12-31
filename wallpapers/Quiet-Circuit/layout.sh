#!/bin/bash
set -eu
cd "$(dirname "$0")"
ffmpeg -v error -y -i art.png -vf 'scale=1590:530:force_original_aspect_ratio=decrease:flags=lanczos,format=gray,pad=1920:2560:960-iw/2:718-ih/2:white' -frames:v 1 Quiet-Circuit.png
ffmpeg -v error -y -i ../../docs/home-header.png -i Quiet-Circuit.png -filter_complex '[1:v]scale=2112:2816,crop=1920:588:96:478,scale=960:294[art];[0:v][art]overlay=0:175' -frames:v 1 Preview.png
