#!/bin/bash
# Open the Google Tasks widget picker and cancel without changing lists.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/widgets.sh "$ANDROID_SERIAL"
center=$(adb exec-out uiautomator dump /dev/tty |python3 -c '
import sys,xml.etree.ElementTree as E,re
data=sys.stdin.buffer.read()
root=E.fromstring(data[:data.index(b"</hierarchy>")+12])
arrow=next(n for n in root.iter("node") if n.get("package")=="dev.vlad.paperhome" and n.get("content-desc")=="Choose task list")
x,y,r,b=map(int,re.findall(r"[0-9]+",arrow.get("bounds")))
print((x+r)//2,(y+b)//2)')
adb shell "input tap $center;sleep 1.5"
picker(){
    adb shell dumpsys window |grep mCurrentFocus |grep -q 'com.google.android.apps.tasks/.*ListWidgetListPickerActivity'
}
picker
adb exec-out uiautomator dump /dev/tty |grep -q 'id/list_widget_picker_radio_button'
picker && adb shell 'input keyevent BACK;sleep 1.5'
bash tests/device.sh "$ANDROID_SERIAL"
echo "PASS Tasks list picker opened and cancelled"
