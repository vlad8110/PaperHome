#!/bin/bash
# Unlocked portrait AiPaper Pro. Start on Home with no unsaved edits.
# Check for the editor and never interact with item contents or Save.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/widgets.sh "$ANDROID_SERIAL"
check(){
    local pkg=$1 x=$2
    adb shell dumpsys window|grep mCurrentFocus|grep -q 'dev.vlad.paperhome/.*HomeActivity'
    adb shell "input tap $x 1046;sleep 1.8"
    adb shell dumpsys window|grep mCurrentFocus|grep -F "$pkg/" >/dev/null
    adb exec-out uiautomator dump /dev/tty |python3 -c 'import sys,xml.etree.ElementTree as E
d=sys.stdin.buffer.read();root=E.fromstring(d[:d.index(b"</hierarchy>")+12])
nodes=[n for n in root.iter("node") if n.get("package")==sys.argv[1]]
assert any(n.get("class","").endswith("EditText") for n in nodes),"No editor"
assert any("Save" in (n.get("text"),n.get("content-desc")) for n in nodes),"No save action"' "$pkg"
    echo "PASS blank editor opened in $pkg"
    adb shell 'input keyevent HOME;sleep 1.6'
}
check com.google.android.apps.tasks 1712
check com.google.android.calendar 872
bash tests/device.sh "$ANDROID_SERIAL"
