#!/bin/bash
# Screenshots of every screen of the app on an emulator, under several conditions (language, theme,
# font size, screen size), for visual review. Run by GitHub Actions after the build; also works with any
# emulator or phone attached over adb. Output: screens/<condition>/<screen>.png and one contact sheet
# per condition, screens/sheet-<condition>.png.
set -u
APK=${1:-AsmaUlHusna-test.apk}
PKG=com.mishkat.asmaaulhusna          # the app ID
ACT=com.hameduddin.asmaulhusna.MainActivity   # the class name inside it
OUT=screens
mkdir -p "$OUT"
adb wait-for-device
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
# No "isn't responding" boxes over the screens: the emulator's launcher is often slow just after boot
adb shell settings put global hide_error_dialogs 1
adb shell settings put secure anr_show_background 0
until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 2; done
sleep 20
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
adb install -r -g "$APK" >/dev/null

# prefs <lang> <theme> [extra xml]: the app's settings for the next screen
prefs() {
  local x="<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>"
  x+="<string name=\"lang\">$1</string><int name=\"theme\" value=\"$2\" />"
  x+="<string name=\"names_list\">common</string><boolean name=\"intro_seen\" value=\"true\" /><boolean name=\"intro_opened\" value=\"true\" />"
  x+="<boolean name=\"recite_help_0\" value=\"true\" /><boolean name=\"recite_help_1\" value=\"true\" /><boolean name=\"recite_help_2\" value=\"true\" />"
  x+="${3:-}${EXTRA:-}</map>"
  adb shell am force-stop $PKG
  echo "$x" | adb shell "run-as $PKG sh -c 'mkdir -p shared_prefs && cat > shared_prefs/asma_prefs.xml'"
}

# shot <dir> <name> <am start arguments...>
shot() {
  local dir=$1 name=$2; shift 2
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
  adb shell am start -W -n $PKG/$ACT "$@" >/dev/null 2>&1
  sleep 2.5
  adb exec-out screencap -p > "$OUT/$dir/$name.png"
}

# scrolled <dir> <name>: the same screen scrolled down one page
scrolled() {
  local size; size=$(adb shell wm size | tail -1 | sed 's/.*: //'); local w=${size%x*} h=${size#*x}
  adb shell input swipe $((w/2)) $((h*3/4)) $((w/2)) $((h/4)) 300
  sleep 1.2
  adb exec-out screencap -p > "$OUT/$1/$2.png"
}

run_condition() { # <name> <lang> <theme> <font scale> <wm size> <density>
  local c=$1 lang=$2 theme=$3
  mkdir -p "$OUT/$c"
  adb shell settings put system font_scale $4
  adb shell wm size $5
  adb shell wm density $6
  sleep 2
  local T=tab P=page
  prefs $lang $theme; shot $c 01-home --ei $T 6
  prefs $lang $theme; shot $c 02-names-list --ei $T 3
  prefs $lang $theme '<boolean name="names_grid" value="true" />'; shot $c 03-names-grid --ei $T 3
  prefs $lang $theme; shot $c 04-names-by-need --ei $T 4 --ei $P 2
  prefs $lang $theme; shot $c 05-names-together --ei $T 4 --ei $P 12
  prefs $lang $theme; shot $c 06-learn-sets --ei $T 0
  prefs $lang $theme; shot $c 07-learn-cards --ei $T 1
  if [ "$lang" = en ]; then prefs $lang $theme; shot $c 08-learn-quiz --ei $T 2; fi
  prefs $lang $theme '<int name="recite_mode" value="0" />'; shot $c 09-recite-voice --ei $T 5
  prefs $lang $theme '<int name="recite_mode" value="1" />'; shot $c 10-recite-hand --ei $T 5
  prefs $lang $theme '<int name="recite_mode" value="2" />'; shot $c 11-recite-turns --ei $T 5
  prefs $lang $theme '<int name="recite_mode" value="0" /><boolean name="recite_help_0" value="false" />'; shot $c 12-recite-help --ei $T 5
  prefs $lang $theme; shot $c 13-more --ei $T 4 --ei $P 0
  prefs $lang $theme; shot $c 14-intro --ei $T 4 --ei $P 1
  prefs $lang $theme; shot $c 15-progress --ei $T 4 --ei $P 4
  prefs $lang $theme; shot $c 16-settings --ei $T 4 --ei $P 5
  prefs $lang $theme; shot $c 17-settings-study --ei $T 4 --ei $P 6; scrolled $c 17b-settings-study
  prefs $lang $theme; shot $c 18-settings-look --ei $T 4 --ei $P 7; scrolled $c 18b-settings-look
  prefs $lang $theme; shot $c 19-settings-widgets --ei $T 4 --ei $P 8
  prefs $lang $theme; shot $c 20-settings-daily --ei $T 4 --ei $P 9
  prefs $lang $theme; shot $c 21-settings-backup --ei $T 4 --ei $P 18
  prefs $lang $theme; shot $c 22-settings-about --ei $T 4 --ei $P 10; scrolled $c 22b-settings-about
  prefs $lang $theme; shot $c 23-welcome --ei $T 4 --ei $P 17; scrolled $c 23b-welcome
  prefs $lang $theme; shot $c 23c-welcome-start --ei $T 4 --ei $P 17 --ei step 1
  prefs $lang $theme; shot $c 24-name-page --ei $T 6 --ei open_name 4; scrolled $c 24b-name-page; scrolled $c 24c-name-page; scrolled $c 24d-name-page
  # One contact sheet per condition
  if command -v montage >/dev/null; then
    montage "$OUT/$c"/*.png -tile 6x -geometry 360x+8+8 -title "$c" -pointsize 28 "$OUT/sheet-$c.png"
  fi
}

#              name         lang theme font  size       density
run_condition phone-en      en   0     1.0   1080x2400  420
run_condition phone-ar      ar   0     1.0   1080x2400  420
run_condition phone-dark    en   6     1.0   1080x2400  420
run_condition large-font    en   0     1.3   1080x2400  420
run_condition small-phone   en   0     1.0   720x1280   320
run_condition foldable-open en   0     1.0   2156x2344  420
EXTRA='<boolean name="translit_on" value="false" />' run_condition no-translit en 0 1.0 1080x2400 420
adb shell wm size reset; adb shell wm density reset; adb shell settings put system font_scale 1.0
ls "$OUT"
