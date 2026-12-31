#!/bin/bash
# Run on the unlocked portrait AiPaper with a configured Tasks widget.
set -eu
cd "$(dirname "$0")/.."
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
host_id(){
 adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity | sed -n 's/.*AppWidgetHostView{\([^ ]*\) .*/\1/p'
}
before=$(host_id)
[[ -n "$before" ]]
adb shell 'input swipe 930 2240 930 1660 275;sleep 1.4'
adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity |grep -F 'dev.vlad.paperhome.AppDrawer{' >/dev/null
adb shell 'input swipe 880 452 880 1100 300;sleep 1.4'
bash tests/device.sh "$ANDROID_SERIAL"
if adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity |grep -F 'dev.vlad.paperhome.AppDrawer{' >/dev/null;then exit 1;fi
[[ "$(host_id)" == "$before" ]] || { echo "FAIL All Apps recreated the Tasks widget"; exit 1; }
echo "PASS All Apps returned to the same Tasks host"
