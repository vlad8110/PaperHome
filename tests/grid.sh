#!/bin/bash
# Use only on unlocked AiPaper Pro Home. No activity content, credentials or prompt responses.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
[[ $(adb shell wm size|tail -1) = *1920x2560 ]]
apps=(com.viwoods.notewriter com.viwoods.schedule com.viwoods.meeting com.viwoods.read com.viwoods.captureLog com.viwoods.memo com.google.android.apps.tasks com.amazon.kindle com.google.android.apps.books com.overdrive.mobile.android.libby com.kobobooks.android com.devhd.feedly org.wikipedia com.android.deskclock com.viwoods.email org.zotero.android com.google.android.apps.labs.language.tailwind com.android.vending com.android.chrome com.google.android.apps.nbu.files com.google.android.apps.docs)
focus(){ adb shell dumpsys window|grep mCurrentFocus|head -1; }
check(){
    [[ "$(focus)" == *dev.vlad.paperhome/*HomeActivity* ]]
    adb shell "input tap $1 $2; sleep .8"
    # A dialog such as the Files access prompt owns window focus.
    # Verify the underlying resumed activity and leave the dialog untouched.
    pass=0
    for i in {1..12};do
        if adb shell dumpsys activity activities|grep topResumedActivity|grep -F "$3/" >/dev/null;then pass=1;break; fi
        sleep .2
    done
    if ((pass));then echo "PASS $3";else echo "CHECK $3";focus;failed=1;fi
    # Allow the Viwoods bookshelf to finish initializing before leaving.
    if [[ $3 == com.viwoods.read ]];then sleep 3;fi
    adb shell 'input keyevent HOME;sleep 1.45'
}
failed=0
for j in "${!apps[@]}";do
    if ((j<${2:-0}));then continue;fi
    check "$((233+242*(j%7)))" "$((1951+192*(j/7)))" "${apps[$j]}"
done
check 590 208 com.android.deskclock
check 1410 160 com.google.android.calendar
check 330 1048 com.viwoods.schedule
check 1355 1048 com.google.android.apps.tasks
exit "$failed"
