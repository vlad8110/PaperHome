#!/bin/bash
# Inspect only the charge scale on the portrait AiPaper Pro.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/clock.sh "$ANDROID_SERIAL"
top=$(adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity | sed -n 's/.*InkBattery{.* 1120,\([0-9]*\)-1720,.*/\1/p')
[[ "$top" =~ ^(264|336|408)$ ]]
adb exec-out screencap -p | ffmpeg -v error -i pipe:0 -vf "crop=600:96:1120:$top" -f rawvideo -pix_fmt gray - | python3 -c '
import sys,subprocess,re
img=sys.stdin.buffer.read()
assert len(img)==600*96
power=subprocess.check_output(["adb","shell","dumpsys battery"],text=True)
def field(key):return int(re.search(r"(?m)^\s*"+key+r": (\d+)",power)[1])
pct=round(field("level")*100/field("scale"))
def ink(i,y):
    return img[(48+y*2)*600+64+8*i]<125
assert all(ink(i,0) for i in range(50)), "missing charge marks"
assert abs(sum(ink(i,6) for i in range(50))*2-pct)<=1, "charge scale disagrees with battery"
assert min(img[:600*8]+img[-600*8:])>180, "charge indicator clips"
print("PASS charge scale, margins and battery reading")'
