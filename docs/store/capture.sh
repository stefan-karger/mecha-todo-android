#!/usr/bin/env bash
# Captures the raw store screenshots (ticket 18) on a running emulator with the debug app and
# its test APK installed (run StoreScreenshotSeed once through Gradle with
# -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true, see that class).
#
#   bash docs/store/capture.sh <serial> <en|de>
#
# Writes docs/store/raw/<lang>/<nn>-<motif>-<light|dark>.png. Every shot starts from freshly seeded,
# valid data (StoreFixture), so the captures are deterministic apart from the date.
set -euo pipefail
export MSYS_NO_PATHCONV=1
SERIAL="$1"; LANG_CODE="$2"
ADB() { "${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}/platform-tools/adb" -s "$SERIAL" "$@"; }
P=stefankarger.mechatodo
OUT="$(dirname "$0")/raw/$LANG_CODE"; mkdir -p "$OUT"

if [ "$LANG_CODE" = de ]; then
  LOCALE=de-DE; SETTINGS="Einstellungen"; DEVICE_DATA="Daten auf diesem Gerät"; STANDBY="Standby"
  FIRST_TASK="Die Woche planen"
else
  LOCALE=en-US; SETTINGS="Settings"; DEVICE_DATA="Device-local data"; STANDBY="Standby"
  FIRST_TASK="Plan the week ahead"
fi

dump() { ADB shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; ADB shell cat /sdcard/u.xml | grep -o '<node [^>]*>'; }
center() { # node matching $1 -> "x y"
  local b; b=$(dump | grep -m1 -- "$1" | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' ')
  set -- $b; echo "$(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))"
}
tap() { ADB shell input tap $(center "$1"); sleep 1.2; }
seed() { # $1 scenario
  ADB shell am force-stop $P
  ADB shell am instrument -w -e class stefankarger.mechatodo.StoreScreenshotSeed -e storeLanguage "$LANG_CODE" \
    -e storeScenario "$1" $P.test/androidx.test.runner.AndroidJUnitRunner | grep -q "OK (1 test)"
  ADB shell am start -W -n $P/.MainActivity >/dev/null; sleep 3
}
shot() { sleep 1; ADB exec-out screencap -p > "$OUT/$1.png"; echo "  $1"; }
completeFirst() { # taps the checkbox in the row of the first active task
  local c; c=$(center "text=\"$FIRST_TASK\""); set -- $c; ADB shell input tap 74 "$2"; sleep 1.5
}

# A calm, fixed status bar: 9:41, full Wi-Fi and battery, no notifications.
ADB shell settings put global sysui_demo_allowed 1
demo() { ADB shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }
demo enter; demo clock -e hhmm 0941; demo battery -e level 100 -e plugged false
demo network -e mobile hide; demo network -e wifi show -e level 4 -e fully true; demo notifications -e visible false
ADB shell cmd locale set-app-locales $P --locales $LOCALE
ADB shell settings put system font_scale 1.0

for MODE in light dark; do
  ADB shell cmd uimode night "$([ $MODE = dark ] && echo yes || echo no)" >/dev/null; sleep 2
  echo "$LANG_CODE $MODE"
  seed Day;     shot "01-focus-$MODE"
  seed Day;     completeFirst; shot "02-xp-$MODE"
  seed Day;     tap "content-desc=\"$SETTINGS\""; shot "03-rank-$MODE"
  seed Full;    ADB shell input swipe 540 1900 540 500 400; sleep 1; tap "text=\"$STANDBY\""; ADB shell input swipe 540 1900 540 900 400; shot "04-standby-$MODE"
  seed Morning; shot "05-link-ready-$MODE"; completeFirst; shot "05-streak-$MODE"
  seed Day;     tap "content-desc=\"$SETTINGS\""; tap "text=\"$DEVICE_DATA\""; ADB shell input swipe 540 1700 540 900 400; shot "06-privacy-$MODE"
done
ADB shell cmd uimode night no >/dev/null
# The device tests expect English; leave the app in English, not in the captured language.
ADB shell cmd locale set-app-locales $P --locales en-US
demo exit
