#!/bin/bash
# Emulator end-to-end: install, grant, make default dialer, seed data,
# screenshot every screen incl. a real simulated incoming call.
PKG=com.glassdial.phone
mkdir -p shots
APK=$(ls app-debug.apk 2>/dev/null || ls *.apk | head -1)
adb install -r "$APK"
for P in READ_CONTACTS WRITE_CONTACTS READ_CALL_LOG WRITE_CALL_LOG READ_PHONE_STATE READ_PHONE_NUMBERS CALL_PHONE ANSWER_PHONE_CALLS POST_NOTIFICATIONS; do
  adb shell pm grant $PKG android.permission.$P 2>/dev/null
done
adb shell cmd role add-role-holder android.app.role.DIALER $PKG
adb shell cmd role get-role-holders android.app.role.DIALER > shots/role.txt

# --- seed contacts (emulator test data) ---
add_contact() {
  NAME="$1"; PHONE="$2"
  adb shell "content insert --uri content://com.android.contacts/raw_contacts --bind starred:i:0" >> shots/seed_log.txt 2>&1
  ID=$(adb shell "content query --uri content://com.android.contacts/raw_contacts --projection _id --sort '_id DESC'" 2>/dev/null | head -1 | grep -oE '_id=[0-9]+' | cut -d= -f2)
  echo "contact $NAME -> raw id $ID" >> shots/seed_log.txt
  adb shell "content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:$ID --bind mimetype:s:vnd.android.cursor.item/name --bind data1:s:'$NAME'" >> shots/seed_log.txt 2>&1
  adb shell "content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:$ID --bind mimetype:s:vnd.android.cursor.item/phone_v2 --bind data1:s:'$PHONE' --bind data2:i:2" >> shots/seed_log.txt 2>&1
}
add_contact "Asha Verma" "+919876543210"
add_contact "Rahul Meena" "+919123456780"
add_contact "Priya Nair" "+919988776655"
NOW=$(date +%s%3N)
add_call() {
  adb shell "content insert --uri content://call_log/calls --bind number:s:'$1' --bind type:i:$2 --bind date:l:$3 --bind duration:i:$4" >> shots/seed_log.txt 2>&1
}
add_call "+919876543210" 3 $((NOW-3000000)) 0
add_call "+919123456780" 2 $((NOW-7000000)) 245
add_call "+919988776655" 1 $((NOW-12000000)) 96
adb shell "content query --uri content://call_log/calls --projection number:type" > shots/calllog_seed.txt 2>&1
adb shell "content query --uri content://com.android.contacts/raw_contacts --projection _id" >> shots/seed_log.txt 2>&1
adb shell "content query --uri content://com.android.contacts/data --projection display_name:data1" > shots/contacts_seed.txt 2>&1

shot() { adb exec-out screencap -p > "shots/$1.png"; }
tap_desc() {
  adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1
  adb pull /sdcard/u.xml /tmp/u.xml >/dev/null 2>&1
  XY=$(python3 - "$1" <<'PY'
import re,sys
k=sys.argv[1]
try: x=open('/tmp/u.xml',encoding='utf8').read()
except: print(""); raise SystemExit
for n in re.findall(r'<node[^>]*>',x):
    if f'content-desc="{k}"' in n:
        m=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n)
        if m:
            a=list(map(int,m.groups())); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
PY
)
  [ -n "$XY" ] && adb shell input tap $XY
  sleep 2
}

# --- keypad ---
adb shell am start -n $PKG/.MainActivity >/dev/null
sleep 6
shot 01_keypad
tap_desc key_5; tap_desc key_9; tap_desc key_0
shot 02_keypad_digits
tap_desc "Backspace"

# --- recents ---
adb shell am start -n $PKG/.MainActivity --es tab recents >/dev/null
sleep 4
shot 03_recents

# --- contacts ---
adb shell am start -n $PKG/.MainActivity --es tab contacts >/dev/null
sleep 4
shot 04_contacts
# open a contact sheet
adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1
adb pull /sdcard/u.xml /tmp/u.xml >/dev/null 2>&1
XY=$(python3 - <<'PY'
import re
x=open('/tmp/u.xml',encoding='utf8').read()
for n in re.findall(r'<node[^>]*>',x):
    if 'text="Asha Verma"' in n:
        m=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n)
        if m:
            a=list(map(int,m.groups())); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
PY
)
[ -n "$XY" ] && adb shell input tap $XY
sleep 3
shot 05_contact_sheet
adb shell input keyevent KEYCODE_BACK

# --- settings ---
adb shell am start -n $PKG/.MainActivity --es tab settings >/dev/null
sleep 4
shot 06_settings

# --- incoming call (simulated through real telephony stack) ---
adb emu gsm call 9876543210 >/dev/null 2>&1 || \
  ( (exec 3<>/dev/tcp/localhost/5554; echo "gsm call 9876543210" >&3; sleep 1; exec 3>&-) )
sleep 6
shot 07_incoming
adb emu gsm accept 9876543210 >/dev/null 2>&1 || \
  ( (exec 3<>/dev/tcp/localhost/5554; echo "gsm accept 9876543210" >&3; sleep 1; exec 3>&-) )
sleep 4
shot 08_incall
adb emu gsm cancel 9876543210 >/dev/null 2>&1 || \
  ( (exec 3<>/dev/tcp/localhost/5554; echo "gsm cancel 9876543210" >&3; sleep 1; exec 3>&-) )
sleep 2
shot 09_after_call

adb logcat -b all -d > shots/logcat.txt 2>&1
grep -iE 'FATAL|AndroidRuntime|am_crash|glassdial.*(Exception|Error)' shots/logcat.txt | tail -40 > shots/crashes.txt
echo "== done =="; ls -la shots/
