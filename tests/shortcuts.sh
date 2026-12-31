#!/bin/bash
# Check Home destinations by package only. Do not interact with open pages or files.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
home(){
    adb shell dumpsys window |grep mCurrentFocus|grep -q 'paperhome.HomeActivity'
}
check(){
    home
    adb shell "input tap $1 $2; sleep 1"
    ok=0
    for i in {1..10}; do
        if adb shell dumpsys activity activities |grep topResumedActivity |grep -F "$3/" >/dev/null; then ok=1;break;fi
        sleep .3
    done
    adb shell 'input keyevent HOME;sleep 1.3'
    home
    [[ $ok == 1 ]] || { echo "FAIL $3";exit 1; }
    echo "PASS $3"
}
check 1200 2335 com.android.chrome
check 1687 2335 com.google.android.apps.docs
adb shell 'input tap 1866 2429; sleep .7'
adb exec-out uiautomator dump /dev/tty |python3 -c 'import sys,xml.etree.ElementTree as ET
d=sys.stdin.buffer.read()
r=ET.fromstring(d[:d.index(b"</hierarchy>")+12])
assert any(n.get("package")=="dev.vlad.paperhome" and n.get("text")=="Android settings" and n.get("bounds")=="[301,1517][1619,1613]" for n in r.iter("node"))'
check 555 1565 com.android.settings
adb shell 'input swipe 930 2240 930 1660 280;sleep 1.3'
home
adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity|grep 'dev.vlad.paperhome.AppDrawer{' >/dev/null
adb shell 'input swipe 900 390 900 1080 290;sleep 1'
home
adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity |grep 'dev.vlad.paperhome.PaperSwipe{'|grep '112,1888-1808,2464' >/dev/null
echo "PASS swipe up for All Apps, down for Home"
