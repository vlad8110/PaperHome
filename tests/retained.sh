#!/bin/bash
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
adb shell dumpsys meminfo dev.vlad.paperhome |awk '/Views: +[0-9]/ && !/WebViews/ {print $0;views=$2} /AppContexts:/ {print $0;contexts=$2} END {exit !(views>0 && views<1300 && contexts<25)}'
