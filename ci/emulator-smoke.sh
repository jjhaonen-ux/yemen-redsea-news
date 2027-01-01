#!/usr/bin/env bash
# Runs on a CI emulator: online launch, then airplane mode and relaunch from the cache.
set -euxo pipefail
PKG=com.jjhaonen.yemennews
mkdir -p shots
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity
sleep 25
adb exec-out screencap -p > shots/1-online.png
adb shell input swipe 500 1600 500 500 400
sleep 2
adb exec-out screencap -p > shots/2-scrolled.png
adb shell cmd connectivity airplane-mode enable
adb shell am force-stop $PKG
sleep 5
adb shell am start -W -n $PKG/.MainActivity
sleep 10
adb exec-out screencap -p > shots/3-airplane.png
adb shell cmd connectivity airplane-mode disable
adb logcat -d > shots/logcat.txt
if grep -A20 "FATAL EXCEPTION" shots/logcat.txt; then exit 1; fi
adb shell pidof $PKG
