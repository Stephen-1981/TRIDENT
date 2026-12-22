#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
image="system-images;android-35;google_apis;x86_64"
sdkmanager "emulator" "$image" > /tmp/trident-sync-sdk.log
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd -n trident-sync -k "$image" -d pixel_5 -p "$ANDROID_AVD_HOME/trident-sync.avd"
printf 'avd.ini.encoding=UTF-8\npath=%s/trident-sync.avd\ntarget=android-35\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/trident-sync.ini"
sudo chown "$(whoami)" /dev/kvm
emulator -avd trident-sync -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader > /tmp/trident-sync-emulator.log 2>&1 &
pid=$!
fixture="$(mktemp -d /tmp/trident-device-receipt-XXXXXXXX)"
nodepid=""; relaypid=""
cleanup(){
    adb reverse --remove tcp:19473 >/dev/null 2>&1 || true
    if [[ -n "$relaypid" ]]; then kill "$relaypid" 2>/dev/null || true; fi
    if [[ -n "$nodepid" ]]; then kill "$nodepid" 2>/dev/null || true; fi
    kill "$pid" 2>/dev/null || true
    rm -rf "$fixture"
}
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
adb shell input keyevent 82
adb shell wm dismiss-keyguard
package=org.lionshare.trident.walletsync
user="$(adb shell am get-current-user | tr -d '\r')"
[[ "$user" =~ ^[0-9]+$ ]]
adb install --user "$user" mobile-native/out/TRIDENT-Wallet-Lab.apk
adb install --user "$user" mobile-native/out/TRIDENT-Wallet-Lab-Test.apk
installed="$(adb shell pm path --user "$user" "$package" | tr -d '\r')"
[[ "$installed" == package:* && "$installed" != *$'\n'* ]]
adb pull "${installed#package:}" "$fixture/installed.apk"
cmp mobile-native/out/TRIDENT-Wallet-Lab.apk "$fixture/installed.apk"
rm "$fixture/installed.apk"
echo TRIDENT_SYNC_INSTALLED_APK_BYTES_MATCH
runner="$package.test/org.lionshare.trident.walletlab.WalletLabInstrumentation"
adb shell pm list instrumentation | grep -F "$runner"
phase(){
    local name="$1" expected="$2"
    adb shell am force-stop --user "$user" "$package"
    timeout 90 adb shell am instrument --user "$user" -w -r -e storage_phase "$name" "$runner" | tr -d '\r' | tee "$fixture/instrument-$name.log"
    grep -Fx 'INSTRUMENTATION_CODE: -1' "$fixture/instrument-$name.log"
    grep -Fx 'INSTRUMENTATION_RESULT: sync_result=TRIDENT_ANDROID_AUTHENTICATED_SYNC_PHASE_OK' "$fixture/instrument-$name.log"
    grep -Fx "INSTRUMENTATION_RESULT: sync_phase=$name" "$fixture/instrument-$name.log"
    grep -Fx "INSTRUMENTATION_RESULT: receipt_state=$expected" "$fixture/instrument-$name.log"
    # Keep log outside the fixture before starting the isolated node harness.
    rm "$fixture/instrument-$name.log"
}
phase create unavailable
adb exec-out run-as "$package" cat no_backup/ci-public-address.txt > "$fixture/public-address.txt"
test -s "$fixture/public-address.txt"
timeout 1200 sudo unshare --net bash -c 'ip link set lo up && exec runuser -u "$1" -- "$2" mobile-native/device-receipt.cjs "$3"' lab "$(id -un)" "$(command -v node)" "$fixture" &
nodepid=$!
wait_file(){
    local name="$1" count="$2"
    for ((i=0;i<count;i++)); do
      if [[ -s "$fixture/$name" ]]; then return; fi
      kill -0 "$nodepid"
      sleep 1
    done
    test -s "$fixture/$name"
}
wait_file checkpoint-2.json 420
printf 'first\n' > "$fixture/relay-stage"
node sync-lab/device/relay.cjs "$fixture" > /tmp/trident-sync-relay.log 2>&1 &
relaypid=$!
for i in {1..20}; do
    kill -0 "$relaypid"
    [[ ! -s "$fixture/pair.json" ]] || break
    sleep 1
done
test -s "$fixture/pair.json"
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-sync-pair.json'" < "$fixture/pair.json"
adb reverse tcp:19473 tcp:19473
adb reverse --list | grep -F 'tcp:19473 tcp:19473'
phase first exact_0.1
printf 'repeat\n' > "$fixture/relay-stage"
phase repeat exact_0.1
touch "$fixture/first-accepted"
wait_file checkpoint-3.json 420
wait "$nodepid"; nodepid=""
printf 'native-forged\n' > "$fixture/relay-stage"
phase native-forged unavailable
printf 'second\n' > "$fixture/relay-stage"
phase second exact_0.3
printf 'wrong-key\n' > "$fixture/relay-stage"
phase wrong-key unavailable
printf 'rollback\n' > "$fixture/relay-stage"
phase rollback unavailable
printf 'restore\n' > "$fixture/relay-stage"
phase restore exact_0.3
for expected in first_PRIOR_0 repeat_PRIOR_2 native-forged_PRIOR_2 second_PRIOR_2 wrong-key_PRIOR_3 rollback_PRIOR_3 restore_PRIOR_3; do
    test "$(grep -Fc "TRIDENT_SYNC_RELAY_STAGE_$expected" /tmp/trident-sync-relay.log)" = 1
done
grep '^TRIDENT_SYNC_RELAY_STAGE_' /tmp/trident-sync-relay.log
adb shell pm clear --user "$user" "$package" | grep -Fx Success
echo TRIDENT_ANDROID_AUTHENTICATED_TWO_NODE_RECEIPTS_DURABLE_CURSOR_NEGATIVES_OK
