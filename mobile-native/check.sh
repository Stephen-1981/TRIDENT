#!/usr/bin/env bash
# Disposable emulator. No production signing, no user seed, no external networking.
set -euo pipefail
cd "$(dirname "$0")/.."
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
image="system-images;android-35;google_apis;x86_64"
sdkmanager "emulator" "$image" > /tmp/trident-native-sdk.log
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd -n trident-native -k "$image" -d pixel_5 -p "$ANDROID_AVD_HOME/trident-native.avd"
printf 'avd.ini.encoding=UTF-8\npath=%s/trident-native.avd\ntarget=android-35\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/trident-native.ini"
sudo chown "$(whoami)" /dev/kvm
emulator -avd trident-native -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader > /tmp/trident-native-emulator.log 2>&1 &
pid=$!
trap 'kill "$pid" || true' EXIT
for i in {1..100}; do
  kill -0 "$pid"
  if [[ $(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; then break; fi
  sleep 2
done
test "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
adb push upstream/target/x86_64-linux-android/debug/examples/trident_android_probe /data/local/tmp/trident_android_probe
adb shell chmod 700 /data/local/tmp/trident_android_probe
result="$(adb shell /data/local/tmp/trident_android_probe | tr -d '\r')"
adb shell rm /data/local/tmp/trident_android_probe
test "$result" = TRIDENT_ANDROID_NATIVE_REGTEST_ADDRESS_RECOVERY_OK
printf '%s\n' "$result"

# Exercise the separate test-only APK and JNI from the actual Android UI.
adb shell input keyevent 82
adb shell wm dismiss-keyguard
package=org.lionshare.trident.walletlab
user="$(adb shell am get-current-user | tr -d '\r')"
[[ "$user" =~ ^[0-9]+$ ]]
adb install --user "$user" mobile-native/out/TRIDENT-Wallet-Lab.apk
# Confirm the installed package and exact exported launcher for the active user.
resolved=""
for i in {1..15}; do
  resolved="$(adb shell cmd package resolve-activity --brief --user "$user" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p "$package" | tr -d '\r' | tail -n 1)"
  if [[ "$resolved" == "$package/.WalletLab" || "$resolved" == "$package/$package.WalletLab" ]]; then break; fi
  sleep 2
done
printf 'Launcher resolved for user %s: %s\n' "$user" "$resolved"
adb shell pm path --user "$user" "$package"
if [[ "$resolved" != "$package/.WalletLab" && "$resolved" != "$package/$package.WalletLab" ]]; then
  adb shell dumpsys package "$package"
  exit 1
fi
adb shell am start -W --user "$user" -n "$resolved"
export TRIDENT_LAB_USER="$user" TRIDENT_LAB_LAUNCHER="$resolved"
python3 - <<'PY'
import os, re, subprocess, time, xml.etree.ElementTree as ET
def adb(*parts):
    return subprocess.check_output(["adb",*parts], text=True)
def tree():
    adb("shell","uiautomator","dump","/sdcard/trident-lab.xml")
    return ET.fromstring(adb("shell","cat","/sdcard/trident-lab.xml"))
def find(text):
    for _ in range(12):
        for n in tree().iter("node"):
            if n.get("text","").startswith(text):
                return n
        time.sleep(2)
    raise SystemExit("Missing expected wallet lab control or status: "+text)
def run():
    find("Ready for offline test")
    button=find("Run native check")
    x1,y1,x2,y2=map(int,re.findall(r"\d+",button.get("bounds")))
    adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
    result=find("PASS · native address and recovery checks")
    print(result.get("text"),flush=True)
run()
adb("shell","am","force-stop","--user",os.environ["TRIDENT_LAB_USER"],"org.lionshare.trident.walletlab")
adb("shell","am","start","-W","--user",os.environ["TRIDENT_LAB_USER"],"-n",os.environ["TRIDENT_LAB_LAUNCHER"])
run()
adb("shell","rm","/sdcard/trident-lab.xml")
print("TRIDENT_ANDROID_JNI_UI_RESTART_OK")
PY
