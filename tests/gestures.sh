#!/bin/bash
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
home=dev.vlad.paperhome
overview=com.android.launcher3/com.android.quickstep.RecentsActivity
focus(){ adb shell dumpsys window |grep mCurrentFocus|head -1; }
expect(){
 for i in {1..15};do
    if [[ $(focus) == *"$1"* ]];then return;fi
    sleep .18
 done
 echo "FAIL expected $1";focus;exit 1
}
run(){
 expect "$1"
 adb shell "input $2; sleep .8"
 expect "$3"
 echo "PASS $2 to $3"
}
reset_home(){
 adb shell 'input keyevent HOME;sleep 1'
 expect "$home"
}
drawer(){
 adb shell dumpsys activity dev.vlad.paperhome/.HomeActivity |grep 'dev.vlad.paperhome.AppDrawer{' >/dev/null
}
apps(){
 if drawer;then echo "FAIL drawer was already open";exit 1;fi
 run "$home" "$1" "$home"
 for i in {1..8};do
    if drawer;then
       echo "PASS Paper Home All Apps"
       adb shell 'input keyevent BACK;sleep .7'
       expect "$home"
       if drawer;then echo 'FAIL Back did not close All Apps';exit 1;fi
       return
    fi
    sleep .3
 done
 echo 'FAIL not on Apps page'
 exit 1
}
for tap in "tap 960 2544;input tap 960 2544" "tap 1790 2544" "swipe 1250 2544 750 2544 275" "swipe 650 2544 1150 2544 275"; do
 run "$home" "$tap" "$overview"
 reset_home
done
run "$home" 'tap 1866 2429' "$home"
run "$home" 'tap 555 1565' com.android.settings
run com.android.settings 'tap 1790 2544' "$overview"
reset_home
run "$home" 'tap 1866 2429' "$home"
run "$home" 'tap 555 1565' com.android.settings
run com.android.settings 'swipe 8 1280 320 1280 240' "$home"
run "$home" 'tap 1866 2429' "$home"
run "$home" 'tap 555 1565' com.android.settings
run com.android.settings 'swipe 960 2544 960 2030 255' "$home"
run "$home" 'tap 1906 1280' dev.vlad.socialmenu
run dev.vlad.socialmenu 'keyevent BACK' "$home"
apps 'swipe 870 520 870 190 250'
for y in 2090 2420 1810 2544;do apps "swipe 960 $y 960 $((y-565)) 245";done
apps 'swipe 420 1140 420 670 245'
