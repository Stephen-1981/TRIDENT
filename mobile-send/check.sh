#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
# Private temporary host fixture and device shell directory; never artifact or log contents.
fixture="$(mktemp -d /tmp/trident-device-send-XXXXXXXX)"
pid=""
nodepid=""
cleanup(){
  adb shell rm -rf /data/local/tmp/trident-send >/dev/null 2>&1 || true
  if [[ -n "$nodepid" ]]; then kill "$nodepid" 2>/dev/null || true; fi
  if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; fi
  rm -rf "$fixture"
}
trap cleanup EXIT
image="system-images;android-35;google_apis;x86_64"
sdkmanager "emulator" "$image" > /tmp/trident-send-sdk.log
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd -n trident-send -k "$image" -d pixel_5 -p "$ANDROID_AVD_HOME/trident-send.avd"
printf 'avd.ini.encoding=UTF-8\npath=%s/trident-send.avd\ntarget=android-35\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/trident-send.ini"
sudo chown "$(whoami)" /dev/kvm
emulator -avd trident-send -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader >/tmp/trident-send-emulator.log 2>&1 &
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
adb shell 'umask 077 && mkdir /data/local/tmp/trident-send'
adb push upstream/target/x86_64-linux-android/debug/examples/trident_mobile_send /data/local/tmp/trident-send/send >/dev/null
adb shell chmod 700 /data/local/tmp/trident-send/send
result="$(timeout 120 adb shell /data/local/tmp/trident-send/send create /data/local/tmp/trident-send | tr -d '\r')"
test "$result" = TRIDENT_ANDROID_DISPOSABLE_SEND_IDENTITY_CREATED
printf '%s\n' "$result"
# Copy only public address from isolated Android. Device seed file never leaves device.
adb exec-out cat /data/local/tmp/trident-send/public-address.txt > "$fixture/public-address.txt"
test -s "$fixture/public-address.txt"
# Host nodes continue running in an isolated network namespace while Android prepares.
timeout 780 sudo unshare --net bash -c 'ip link set lo up && exec runuser -u "$1" -- "$2" mobile-send/fixture.cjs "$3"' lab "$(id -un)" "$(command -v node)" "$fixture" &
nodepid=$!
for i in {1..240}; do
  kill -0 "$nodepid"
  if [[ -f "$fixture/ready" ]]; then break; fi
  sleep 1
done
test -f "$fixture/ready" && test -s "$fixture/blocks-2.json" && test -s "$fixture/checkpoint-2.json"
adb push "$fixture/blocks-2.json" /data/local/tmp/trident-send/blocks.json >/dev/null
adb push "$fixture/checkpoint-2.json" /data/local/tmp/trident-send/checkpoint.json >/dev/null
result="$(timeout 180 adb shell 'RAYON_NUM_THREADS=2 /data/local/tmp/trident-send/send prepare /data/local/tmp/trident-send' | tr -d '\r')"
printf '%s\n' "$result" | grep -Ex 'TRIDENT_ANDROID_LOCK_PROOF_TRACE_HEIGHT=[0-9]+'
printf '%s\n' "$result" | grep -Ex 'TRIDENT_ANDROID_LOCK_PROOF_ELAPSED_MS=[0-9]+'
markers="$(printf '%s\n' "$result" | grep -vE '^TRIDENT_ANDROID_LOCK_PROOF_(TRACE_HEIGHT|ELAPSED_MS)=[0-9]+$')"
test "$markers" = "$(printf '%s\n%s\n%s\n%s' TRIDENT_ANDROID_REGTEST_LUSTRATION_POLICY_VALIDATED TRIDENT_ANDROID_NATIVE_TRANSACTION_VM_VALIDATED TRIDENT_ANDROID_REAL_LOCK_PROOF_VERIFIED TRIDENT_ANDROID_PUBLIC_REGTEST_MOCK_PROOF_TX_EXPORTED)"
printf '%s\n' "$result"
# Public RPC transaction only. No seed, private witness, wallet material or other files pulled.
adb exec-out cat /data/local/tmp/trident-send/transaction.json > "$fixture/transaction.tmp"
test -s "$fixture/transaction.tmp"
mv "$fixture/transaction.tmp" "$fixture/transaction.json"
wait "$nodepid"
nodepid=""
echo TRIDENT_ANDROID_DEVICE_REGTEST_SEND_GATE_OK
