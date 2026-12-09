#!/usr/bin/env bash
# Run against an isolated emulator; checks install/launch/resume and captures evidence.
set -euo pipefail
apk_dir="${1:?APK output directory}"
report_dir="${2:-composeApp/build/reports/android-smoke}"
mkdir -p "$report_dir"
adb wait-for-device
api=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
for flavor in phone tv; do
  apk=$(find "$apk_dir/$flavor/debug" -name '*x86_64*debug.apk' -print -quit)
  if [[ -z "$apk" ]]; then
    apk=$(find "$apk_dir/$flavor/debug" -name '*universal*debug.apk' -print -quit)
  fi
  [[ -n "$apk" ]] || { echo "Missing emulator-compatible $flavor debug APK" >&2; exit 1; }
  app_id=com.r3ap3redit.mizuki
  [[ "$flavor" == tv ]] && app_id="$app_id.tv"
  adb install -r "$apk"
  adb logcat -c
  adb shell am start -W -n "$app_id/com.r3ap3redit.anisurgex.MainActivity"
  sleep 15
  adb shell pidof "$app_id" > "$report_dir/api-$api-$flavor.pid"
  # Exercise warm resume; force-stop is deliberately avoided to preserve onNewIntent behavior.
  adb shell input keyevent KEYCODE_HOME
  adb shell am start -W -n "$app_id/com.r3ap3redit.anisurgex.MainActivity"
  sleep 5
  adb shell pidof "$app_id" >/dev/null
  pid=$(tr -d '\r\n' < "$report_dir/api-$api-$flavor.pid" | cut -d' ' -f1)
  adb logcat -d --pid="$pid" > "$report_dir/api-$api-$flavor.log"
  if grep -E 'FATAL EXCEPTION|Fatal signal' "$report_dir/api-$api-$flavor.log"; then exit 1; fi
  adb exec-out screencap -p > "$report_dir/api-$api-$flavor.png"
  adb shell am force-stop "$app_id"
  echo "Verified API $api $flavor install, launch, and warm resume"
done
