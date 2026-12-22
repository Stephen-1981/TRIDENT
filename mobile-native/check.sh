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
fixture="$(mktemp -d /tmp/trident-device-receipt-XXXXXXXX)"
send_fixture="";nodepid=""
cleanup(){ if [[ -n "$nodepid" ]]; then kill "$nodepid" 2>/dev/null || true; fi; kill "$pid" 2>/dev/null || true; rm -rf "$fixture"; if [[ -n "$send_fixture" ]]; then rm -rf "$send_fixture"; fi; }
trap cleanup EXIT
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
installed="$(adb shell pm path --user "$user" "$package" | tr -d '\r')"
printf '%s\n' "$installed"
[[ "$installed" == package:* && "$installed" != *$'\n'* ]]
adb pull "${installed#package:}" /tmp/trident-installed.apk
cmp mobile-native/out/TRIDENT-Wallet-Lab.apk /tmp/trident-installed.apk
rm /tmp/trident-installed.apk
echo TRIDENT_INSTALLED_APK_BYTES_MATCH
if [[ "$resolved" != "$package/.WalletLab" && "$resolved" != "$package/$package.WalletLab" ]]; then
  adb shell dumpsys package "$package"
  exit 1
fi
adb shell am start -W --user "$user" -n "$resolved"
# Use a separate Android instrumentation APK to examine actual secure Activity
# controls. The production-shaped Lab APK grants no extra permissions.
adb install --user "$user" mobile-native/out/TRIDENT-Wallet-Lab-Test.apk
runner="$package.test/$package.WalletLabInstrumentation"
adb shell pm list instrumentation | grep -F "$runner"
for pass in create reopen receipt receipt_reopen receipt_second receipt_second_reopen forged_tip tamper missing_key; do
  if [[ "$pass" == receipt ]]; then
    adb exec-out run-as "$package" cat no_backup/ci-public-address.txt > "$fixture/public-address.txt"
    test -s "$fixture/public-address.txt"
    sudo unshare --net bash -c 'ip link set lo up && exec runuser -u "$1" -- "$2" mobile-native/device-receipt.cjs "$3"' lab "$(id -un)" "$(command -v node)" "$fixture"
    test -s "$fixture/blocks-2.json" && test -s "$fixture/checkpoint-2.json"
    adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-blocks.json'" < "$fixture/blocks-2.json"
    adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-checkpoint.json'" < "$fixture/checkpoint-2.json"
  elif [[ "$pass" == receipt_second ]]; then
    test -s "$fixture/blocks-3.json" && test -s "$fixture/checkpoint-3.json"
    adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-blocks.json'" < "$fixture/blocks-3.json"
    adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-checkpoint.json'" < "$fixture/checkpoint-3.json"
  elif [[ "$pass" == forged_tip ]]; then
    node -e 'const fs=require("node:fs"), cp=JSON.parse(fs.readFileSync(process.argv[1]));cp.tip="0".repeat(80);process.stdout.write(JSON.stringify(cp))' "$fixture/checkpoint-3.json" > "$fixture/forged.json"
    adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-checkpoint.json'" < "$fixture/forged.json"
  elif [[ "$pass" == tamper ]]; then
    adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-checkpoint.json'" < "$fixture/checkpoint-3.json"
  fi
  adb shell am force-stop --user "$user" "$package"
  adb logcat -c
  if ! timeout 90 adb shell am instrument --user "$user" -w -r -e storage_phase "$pass" "$runner" | tr -d '\r' | tee "/tmp/trident-instrument-$pass.log"; then
    adb logcat -d -s AndroidRuntime:E TRIDENTWalletLab:E
    exit 1
  fi
  if ! python3 mobile-native/verify-instrumentation.py "/tmp/trident-instrument-$pass.log" "$pass"; then
    adb logcat -d -s AndroidRuntime:E TRIDENTWalletLab:E
    adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity|walletlab' || true
    exit 1
  fi
done
adb shell "run-as $package rm -f no_backup/ci-receipt-blocks.json no_backup/ci-receipt-checkpoint.json no_backup/ci-public-address.txt"
# New independent disposable identity; retain preceding nine V5 checks intact.
adb shell pm clear --user "$user" "$package" | grep -Fx Success
send_fixture="$(mktemp -d /tmp/trident-device-send-XXXXXXXX)"
instrument_send(){
  local pass="$1"
  adb shell am force-stop --user "$user" "$package"
  timeout 90 adb shell am instrument --user "$user" -w -r -e storage_phase "$pass" "$runner" | tr -d '\r' | tee "/tmp/trident-instrument-$pass.log"
  python3 mobile-native/verify-instrumentation.py "/tmp/trident-instrument-$pass.log" "$pass"
}
instrument_send create
adb exec-out run-as "$package" cat no_backup/ci-public-address.txt > "$send_fixture/public-address.txt"
test -s "$send_fixture/public-address.txt"
timeout 1200 sudo unshare --net bash -c 'ip link set lo up && exec runuser -u "$1" -- "$2" mobile-native/device-send.cjs "$3"' lab "$(id -un)" "$(command -v node)" "$send_fixture" &
nodepid=$!
for i in {1..420}; do
  kill -0 "$nodepid"
  if [[ -f "$send_fixture/ready" ]]; then break; fi
  sleep 1
done
test -f "$send_fixture/ready" && test -s "$send_fixture/blocks-2.json" && test -s "$send_fixture/checkpoint-2.json"
push_checkpoint(){
   adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-blocks.json'" < "$send_fixture/blocks-$1.json"
   adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-checkpoint.json'" < "$send_fixture/checkpoint-$1.json"
}
push_checkpoint 2
instrument_send send_review
instrument_send send_pending
# Only the already prepared public RPC transaction; no user seed, witness or vault export.
adb exec-out run-as "$package" cat no_backup/ci-public-send.json > "$send_fixture/transaction.tmp"
test -s "$send_fixture/transaction.tmp"; mv "$send_fixture/transaction.tmp" "$send_fixture/transaction.json"
wait "$nodepid"; nodepid=""
test -s "$send_fixture/blocks-3.json" && test -s "$send_fixture/checkpoint-3.json"
push_checkpoint 3
instrument_send send_spent
instrument_send send_spent_reopen
node -e 'const fs=require("node:fs"), cp=JSON.parse(fs.readFileSync(process.argv[1]));cp.tip="0".repeat(80);process.stdout.write(JSON.stringify(cp))' "$send_fixture/checkpoint-3.json" > "$send_fixture/forged.json"
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-checkpoint.json'" < "$send_fixture/forged.json"
instrument_send send_forged
adb shell pm clear --user "$user" "$package" | grep -Fx Success
echo TRIDENT_ANDROID_PROTECTED_SEND_CONSENT_PENDING_CONFIRMED_ZERO_REOPEN_FORGED_REJECTED
adb uninstall "$package.test"
echo TRIDENT_ANDROID_APP_CHECKPOINT_BALANCES_0_1_AND_0_3_UNSPENT_REOPEN_FORGED_TIP_REJECTED
echo TRIDENT_ANDROID_JNI_UI_RESTART_OK
echo TRIDENT_ANDROID_PROTECTED_VAULT_CREATE_REOPEN_TAMPER_MISSING_KEY_OK

echo TRIDENT_ANDROID_RECEIVE_UI_STABLE_AND_FAIL_CLOSED_OK
