#!/bin/bash
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
pid=$(adb shell pidof dev.vlad.paperhome)
count(){
    adb shell logcat -b main -d --pid="$pid" -s PaperRefresh:I|grep -c 'Full frame requested' || true
}
drawer(){
    adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity |grep 'dev.vlad.paperhome.AppDrawer{' >/dev/null
}
n=$(count)
for pull in '970 560 970 1360 240' '680 916 690 1340 940' '1460 125 1460 535 350';do
    adb shell 'input swipe 770 2280 770 1560 280;sleep 1'
    drawer
    adb shell 'input swipe 450 990 452 1040 210;sleep .45'
    drawer
    adb shell "input swipe $pull;sleep 1"
    if drawer;then echo 'FAIL swipe down left All Apps open';exit 1;fi
    adb shell dumpsys window|grep mCurrentFocus|grep -q 'paperhome.HomeActivity'
    adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity |grep -F 'dev.vlad.paperhome.PaperSwipe{' |grep -F '112,1888-1808,2464' >/dev/null
    [[ $(count) == "$n" ]]
    echo "PASS swipe $pull returns Home without refreshing"
done
