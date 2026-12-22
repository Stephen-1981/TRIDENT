#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
# Private temporary host fixture and device shell directory; never artifact or log contents.
fixture="$(mktemp -d /tmp/trident-proof-XXXXXXXX)"
pid=""
cleanup(){
  adb shell rm -rf /data/local/tmp/trident-proof >/dev/null 2>&1 || true
  if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; fi
  rm -rf "$fixture"
}
trap cleanup EXIT
sudo unshare --net bash -c 'ip link set lo up && exec runuser -u "$1" -- "$2" mobile-proof/fixture.cjs "$3"' lab "$(id -un)" "$(command -v node)" "$fixture"
test -s "$fixture/recipient.json" && test -s "$fixture/blocks.json"
image="system-images;android-35;google_apis;x86_64"
sdkmanager "emulator" "$image" > /tmp/trident-proof-sdk.log
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd -n trident-proof -k "$image" -d pixel_5 -p "$ANDROID_AVD_HOME/trident-proof.avd"
printf 'avd.ini.encoding=UTF-8\npath=%s/trident-proof.avd\ntarget=android-35\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/trident-proof.ini"
sudo chown "$(whoami)" /dev/kvm
emulator -avd trident-proof -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader >/tmp/trident-proof-emulator.log 2>&1 &
pid=$!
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
adb shell 'umask 077 && mkdir /data/local/tmp/trident-proof'
adb push "$fixture/recipient.json" "$fixture/blocks.json" /data/local/tmp/trident-proof/ >/dev/null
adb shell chmod 600 /data/local/tmp/trident-proof/recipient.json /data/local/tmp/trident-proof/blocks.json
adb push upstream/target/x86_64-linux-android/debug/examples/trident_mobile_proof /data/local/tmp/trident-proof/scan >/dev/null
adb shell chmod 700 /data/local/tmp/trident-proof/scan
result="$(timeout 120 adb shell /data/local/tmp/trident-proof/scan /data/local/tmp/trident-proof | tr -d '\r')"
test "$result" = "$(printf '%s\n%s\n%s' TRIDENT_ANDROID_LOCAL_UNSPENT_PROOF_0_10000000 TRIDENT_ANDROID_SPENT_OUTPUT_NO_LONGER_VERIFIES TRIDENT_ANDROID_PROOF_NEGATIVES_OK)"
printf '%s\n' "$result"
