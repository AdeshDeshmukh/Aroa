#!/usr/bin/env bash
set -euo pipefail

package=com.aroa.app.debug
adb shell settings put global hide_error_dialogs 1
adb shell am force-stop com.android.launcher3
adb shell wm dismiss-keyguard
adb install app/build/outputs/apk/foss/debug/app-foss-debug.apk
adb install -t app/build/outputs/apk/androidTest/foss/debug/app-foss-debug-androidTest.apk
result=$(adb shell am instrument -w -r -e class com.aroa.app.ui.dashboard.DashboardCaptureTest \
    "$package.test/androidx.test.runner.AndroidJUnitRunner")
printf '%s\n' "$result"
grep -Eq '^OK \(1 test\)' <<< "$result"

mkdir -p home-captures
files=$(adb shell run-as "$package" ls files/home-captures)
while IFS= read -r image; do
    [[ $image =~ ^[a-z]+(-[a-z]+)?(-[0-9]+)?\.png$ ]] || exit 1
    adb exec-out run-as "$package" cat "files/home-captures/$image" > "home-captures/$image"
done <<< "$files"

test -s home-captures/welcome.png
test -s home-captures/fresh-home.png
test -s home-captures/recorded-home.png
