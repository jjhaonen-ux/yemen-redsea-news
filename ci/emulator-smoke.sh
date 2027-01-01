#!/usr/bin/env bash
# Runs on a CI emulator: drives the main screens, then airplane mode and relaunch from the cache.
set -euxo pipefail
PKG=com.jjhaonen.yemennews
mkdir -p shots
shot() { adb exec-out screencap -p > "shots/$1.png"; }
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity
sleep 25
# The emulator network can come up after the app's first request; pull to refresh once.
adb shell input swipe 540 800 540 1900 300
sleep 25
adb logcat -d -s Feed:W > shots/feed-errors.txt
shot 01-home
python3 ci/ui.py "البحر الأحمر"; shot 02-redsea-filter
python3 ci/ui.py "الكل"
adb shell input tap 540 900; sleep 4; shot 03-detail
python3 ci/ui.py "حفظ"; adb shell input keyevent BACK; sleep 2
python3 ci/ui.py "الخريطة"; shot 08-map
# Tap near the middle of the map to open a region sheet.
adb shell input tap 470 1250; sleep 4; shot 09-map-sheet
adb shell input keyevent BACK; sleep 2
python3 ci/ui.py "المحفوظات"; shot 04-saved
python3 ci/ui.py "الإعدادات"; shot 05-settings
python3 ci/ui.py "داكن"; python3 ci/ui.py "الأخبار"; shot 06-dark
python3 ci/ui.py "الإعدادات"; python3 ci/ui.py "فاتح"
adb shell cmd connectivity airplane-mode enable
adb shell am force-stop $PKG
sleep 5
adb shell am start -W -n $PKG/.MainActivity
sleep 12
shot 07-airplane
adb shell cmd connectivity airplane-mode disable
adb logcat -d > shots/logcat.txt
if grep -A20 "FATAL EXCEPTION" shots/logcat.txt; then exit 1; fi
adb shell pidof $PKG
