#!/bin/bash
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
pkg=dev.vlad.paperhome
pid=$(adb shell pidof "$pkg")
test -n "$pid"
sample(){
  [[ $(adb shell pidof "$pkg") == "$pid" ]]
  adb shell dumpsys window |grep mCurrentFocus |grep "$1" >/dev/null
  adb shell "dumpsys gfxinfo $pkg;dumpsys meminfo $pkg" | awk -v focus="$1" '/KiB .*VRI\[HomeActivity/{n++} /Total ViewRootImpl/{r=$NF} /Graphics:/{g=$2} /TOTAL PSS:/{print "Home surfaces",n+0,"roots",r,"graphics",g,"resident PSS",$3-$NF,"KiB"; if (r!=3 || (focus=="com.android.settings" ? n!=0 : (n<1 || n>6)))exit 1}'
}
for i in 1 2 3; do
  adb shell dumpsys window|grep mCurrentFocus|grep -q "$pkg/.*HomeActivity"
  adb shell 'am start -W -a android.settings.DISPLAY_SETTINGS >/dev/null;sleep 1.4'
  sample com.android.settings
  adb shell dumpsys window|grep mCurrentFocus|grep -q com.android.settings
  adb shell 'input keyevent HOME;sleep 1.6'
  sample "$pkg"
done
