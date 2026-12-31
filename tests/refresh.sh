#!/bin/bash
# Unlocked portrait AiPaper Pro. Check only the launcher's own refresh requests.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
[[ $(adb shell wm size|tail -1) == *1920x2560 ]]
pid=$(adb shell pidof dev.vlad.paperhome)
count() {
    adb shell logcat -b main -d --pid="$pid" -s PaperRefresh:I |grep -c 'Full frame requested' || true
}
home(){
    [[ $(adb shell pidof dev.vlad.paperhome) == "$pid" ]]
    adb shell dumpsys window|grep mCurrentFocus |grep -q 'dev.vlad.paperhome/.*HomeActivity'
}
check(){
    home
    local n=$(count)
    adb shell "input swipe $1 $2 $3 $4 $5; sleep 1"
    home
    if [[ $(count) -ne $((n+$6)) ]];then echo "FAIL $7 expected $6 refresh requests";exit 1;fi
    echo "PASS $7"
}
check 1050 220 1050 780 300 1 wallpaper
check 800 409 800 750 930 1 slow
check 410 1048 420 1400 300 1 upcoming
check 1270 1048 1260 1270 320 1 tasks-heading
check 715 1930 716 2290 355 1 icons
check 900 410 902 470 185 0 short
check 1000 450 1280 780 340 0 diagonal
