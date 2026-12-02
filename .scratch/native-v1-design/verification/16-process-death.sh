#!/usr/bin/env bash
# Real process death at critical moments (ticket 16). Usage: death.sh <serial>
# After every kill the app restarts and the stored state must be "fully done" or "not done", never twice.
export MSYS_NO_PATHCONV=1
S="$1"; P=stefankarger.mechatodo
ADB() { "$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe" -s "$S" "$@"; }
FAIL=0

dump() { ADB shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; ADB shell cat /sdcard/u.xml | grep -o '<node [^>]*>'; }
center() { # $1 = grep pattern on a node; prints "x y"
  local b; b=$(dump | grep -m1 -- "$1" | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' ')
  set -- $b; [ -n "$4" ] && echo "$(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))"
}
tap() { local c; c=$(center "$1"); [ -z "$c" ] && { echo "  !! not found: $1"; return 1; }; ADB shell input tap $c; }
start() { ADB shell am start -W -n $P/.MainActivity >/dev/null; sleep 2; }
fresh() { ADB shell pm clear $P >/dev/null; start; }
add() { tap 'class="android.widget.EditText"'; sleep 0.5; ADB shell input text "$1"; ADB shell input keyevent 66; sleep 1; ADB shell input keyevent 111; sleep 0.5; }
hud() { dump | grep -o 'content-desc="Level [^"]*"'; }
has() { dump | grep -c -- "$1"; }
check() { # $1 = label, $2 = condition result (0 = ok)
  if [ "$2" = 0 ]; then echo "  ok   $1"; else echo "  FAIL $1"; FAIL=1; fi
}

for d in 0 100 250 500 1000; do
  echo "== delay ${d} ms"

  # A: complete, then die. One award at most, consistent with the task's status.
  fresh; add "PD%sAlpha"
  ADB shell "input tap $(center 'content-desc="Complete PD Alpha"'); sleep $(awk "BEGIN{print $d/1000}"); am force-stop $P"
  start; h=$(hud); done1=$(has 'content-desc="Reopen PD Alpha"'); active=$(has 'content-desc="Complete PD Alpha"')
  if echo "$h" | grep -q "Level 0, Cadet: 0 of 10 XP"; then r=$([ "$active" = 1 ] && echo 0 || echo 1); else r=$([ "$active" = 0 ] && echo "$h" | grep -q "Level 1" && echo 0 || echo 1); fi
  check "complete+kill: $h" "$r"

  # B: delete, then die. The task is gone or still there, and no Undo offer survives the restart.
  fresh; add "PD%sBeta"
  ADB shell "input tap $(center 'content-desc="Delete PD Beta"'); sleep $(awk "BEGIN{print $d/1000}"); am force-stop $P"
  start; undo=$(has 'Undo delete of'); present=$(has 'text="PD Beta"')
  check "delete+kill: present=$present, undo offers=$undo" "$([ "$undo" = 0 ] && echo 0 || echo 1)"

  # C: delete, Undo, then die. The task exists exactly once.
  fresh; add "PD%sGamma"; tap 'content-desc="Delete PD Gamma"'; sleep 1
  ADB shell "input tap $(center 'content-desc="Undo delete of PD Gamma"'); sleep $(awk "BEGIN{print $d/1000}"); am force-stop $P"
  start; n=$(has 'text="PD Gamma"')
  check "undo+kill: copies=$n" "$([ "$n" -le 1 ] && echo 0 || echo 1)"

  # D: erase, then die. Everything erased or nothing.
  fresh; add "PD%sDelta"; tap 'content-desc="Complete PD Delta"'; sleep 2
  tap 'content-desc="Settings"'; sleep 1.5
  ADB shell input swipe 540 2000 540 600 300; sleep 1
  tap 'text="Erase local data"'; sleep 1          # opens the section
  ADB shell input swipe 540 2000 540 600 300; sleep 1
  c=$(dump | grep 'text="Erase local data"' | tail -n 1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' '); set -- $c
  ADB shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); sleep 1   # the button
  c=$(dump | grep 'text="Erase local data"' | tail -n 1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' '); set -- $c
  ADB shell "input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); sleep $(awk "BEGIN{print $d/1000}"); am force-stop $P"   # confirm
  start; h=$(hud); task=$(has 'PD Delta')
  if echo "$h" | grep -q "Level 0"; then r=$([ "$task" = 0 ] && echo 0 || echo 1); else r=$([ "$task" -ge 1 ] && echo 0 || echo 1); fi
  check "erase+kill: $h, task rows=$task" "$r"

  # E: type a draft, then die. The composer shows nothing or the typed text, never something else.
  fresh; tap 'class="android.widget.EditText"'; sleep 0.5
  ADB shell "input text Draft%sEpsilon; sleep $(awk "BEGIN{print $d/1000}"); am force-stop $P"
  start; t=$(dump | grep -m1 'class="android.widget.EditText"' | grep -o 'text="[^"]*"')
  # Typing goes letter by letter, so a kill mid-typing keeps the last saved prefix: any prefix is fine.
  v=$(echo "$t" | sed 's/^text="//; s/"$//'); [ "$v" = "New task" ] && v=""
  check "draft+kill: '$v'" "$(case "Draft Epsilon" in "$v"*) echo 0;; *) echo 1;; esac)"
done
echo "RESULT $([ $FAIL = 0 ] && echo PASS || echo FAIL)"
