#!/bin/bash
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
adb shell 'input swipe 930 2240 930 1660 280;sleep 1.4'
adb shell dumpsys window|grep mCurrentFocus|grep -q 'dev.vlad.paperhome/.*HomeActivity' || { echo 'FAIL All Apps left Paper Home';exit 1; }
adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity |grep 'dev.vlad.paperhome.AppDrawer{' >/dev/null
echo "PASS All Apps inside Paper Home"
# The target fixture fits in a single portrait page.
check_page() {
    adb exec-out uiautomator dump /dev/tty |python3 -c 'import sys,xml.etree.ElementTree as ET
d=sys.stdin.buffer.read()
r=ET.fromstring(d[:d.index(b"</hierarchy>")+12])
nodes=[n for n in r.iter("node") if n.get("package")=="dev.vlad.paperhome"]
labels={n.get("text") for n in nodes}
assert "All Apps" in labels
assert all(s in labels for s in sys.argv[1:]),sys.argv[1:]
assert "Upcoming" not in labels'
}
check_page "Clock" "Zotero" "Search apps" "Settings" "Chrome" "Drive"
adb shell 'input tap 1430 156;sleep .9;input text clock;sleep .65'
check_page "Clock" "1 app"
adb shell 'input tap 216 391; sleep 1.25'
adb shell dumpsys window|grep mCurrentFocus|grep -q com.android.deskclock
adb shell 'input keyevent HOME;sleep 1.5'
bash tests/device.sh "$ANDROID_SERIAL"
echo "PASS search, launch Clock and return Home"
