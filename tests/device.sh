#!/bin/bash
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial required}
[[ "$(adb shell getprop ro.product.model)" == "AiPaper Pro" ]]
pkg=dev.vlad.paperhome
[[ "$(adb shell cmd role get-role-holders android.app.role.HOME)" == "$pkg" ]] || { echo "FAIL Paper Home is not default Home"; exit 1; }
adb shell dumpsys window |grep mCurrentFocus |grep -q "$pkg/.\{0,25\}HomeActivity"
adb shell dumpsys accessibility |grep -F "Service[label=Paper gestures," >/dev/null
adb shell dumpsys appwidget |grep -A1 "host=.*pkg:$pkg}"|grep -q 'com.google.android.apps.tasks.features.widgetlarge.ListWidgetProvider'
if adb shell dumpsys window windows |grep -E 'Window #.*(Paper Home shortcuts|Paper Home agenda|Quick Bar left Back)';then exit 1;fi
if adb shell dumpsys package "$pkg" | grep -E 'android.permission.(DUMP|PACKAGE_USAGE_STATS|WRITE_CALENDAR|INTERNET)' >/dev/null; then
   echo "FAIL unexpected permission"
   exit 1
fi
adb shell dumpsys package "$pkg"|grep -F 'android.permission.READ_CALENDAR: granted=true' >/dev/null
echo "PASS default Home, gestures, Tasks, no duplicate overlays"
