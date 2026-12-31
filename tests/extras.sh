#!/bin/bash
# Check the menu, search and blank wallpaper interactions. Do not toggle debugging.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
home=dev.vlad.paperhome
expect() { adb shell dumpsys window|grep mCurrentFocus|grep -F "$1" >/dev/null; }
input(){ adb shell "input $*;sleep .85"; }
label() {
    # Keep personal widget data off the test log.
    adb exec-out uiautomator dump /dev/tty |python3 -c 'import sys,xml.etree.ElementTree as E
data=sys.stdin.buffer.read()
root=E.fromstring(data[:data.index(b"</hierarchy>")+12])
assert any(n.get("package")==sys.argv[1] and n.get("text")==sys.argv[2] for n in root.iter("node")),sys.argv[2]' "$1" "$2"
}
reset_home() { input keyevent HOME; expect "$home"; }
expect "$home"
input swipe 450 240 1400 240 320
label "$home" 'Change Tasks list'
echo "PASS Widgets shortcut and bound Tasks option"
reset_home
input swipe 1400 240 460 240 320
expect com.viwoods.memo
echo "PASS Notes shortcut to Quick Memo"
reset_home
input tap 1866 2330
label "$home" 'Search apps'
echo "PASS app search"
reset_home
input tap 1866 2429
label "$home" 'Home icon pack'
echo "PASS Home menu"
[[ $(adb shell settings get global adb_wifi_enabled) == 1 ]] || { reset_home;exit 0; }
label "$home" 'Wireless debugging'
input tap 555 1278
sleep 3
expect com.android.settings
label com.android.settings 'Use wireless debugging'
echo "PASS Wireless debugging shortcut"
reset_home
