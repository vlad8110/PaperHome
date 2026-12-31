#!/bin/bash
# Repeatedly detach and rebind Tasks on the actual tablet. No widget interactions.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
pid=$(adb shell pidof dev.vlad.paperhome)
for batch in 1 2 3 4;do
 adb shell 'for i in 1 2 3 4 5 6 7 8 9 10;do
    dumpsys window |grep mCurrentFocus|grep -q "dev.vlad.paperhome/.*HomeActivity" || exit 1
    am start -W -a android.settings.DISPLAY_SETTINGS >/dev/null
    sleep .48
    dumpsys window |grep mCurrentFocus|grep -q com.android.settings || exit 1
    input keyevent HOME;sleep .82
 done'
 [[ $(adb shell pidof dev.vlad.paperhome) == "$pid" ]]
 echo "Completed $((10*batch)) cycles"
 adb shell 'dumpsys meminfo dev.vlad.paperhome|grep -E "Views: |AppContexts:|TOTAL PSS:|Java Heap:"|head -4'
done
bash tests/retained.sh "$ANDROID_SERIAL"
