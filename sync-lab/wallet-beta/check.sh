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
fixture="$(mktemp -d /tmp/trident-device-send-XXXXXXXX)"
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
package=org.lionshare.trident.walletbeta
user="$(adb shell am get-current-user | tr -d '\r')"
[[ "$user" =~ ^[0-9]+$ ]]
adb install --user "$user" mobile-native/out/TRIDENT-Wallet-Lab.apk
adb install --user "$user" mobile-native/out/TRIDENT-Wallet-Lab-Test.apk
installed="$(adb shell pm path --user "$user" "$package" | tr -d '\r')"
[[ "$installed" == package:* && "$installed" != *$'\n'* ]]
# A transient emulator/adbd transfer interruption must not skip exact-byte verification.
verified=false
for attempt in 1 2 3; do
    rm -f "$fixture/installed.apk"
    if timeout 60 adb pull "${installed#package:}" "$fixture/installed.apk" &&
       cmp -s mobile-native/out/TRIDENT-Wallet-Lab.apk "$fixture/installed.apk"; then
        verified=true
        break
    fi
    echo "TRIDENT_SYNC_APK_PULL_RETRY_$attempt"
    sleep 2
done
if [[ "$verified" != true ]]; then
    echo TRIDENT_SYNC_INSTALLED_APK_BYTES_NOT_VERIFIED
    exit 1
fi
rm "$fixture/installed.apk"
echo TRIDENT_SYNC_INSTALLED_APK_BYTES_MATCH
runner="$package.test/org.lionshare.trident.walletlab.WalletLabInstrumentation"
adb shell pm list instrumentation | grep -F "$runner"
phase(){
    local name="$1" expected="$2" sendstate="$3"
    adb shell am force-stop --user "$user" "$package"
    timeout 90 adb shell am instrument --user "$user" -w -r -e storage_phase "$name" "$runner" | tr -d '\r' | tee "$fixture/instrument-$name.log"
    grep -Fx 'INSTRUMENTATION_CODE: -1' "$fixture/instrument-$name.log"
    grep -Fx 'INSTRUMENTATION_RESULT: sync_result=TRIDENT_ANDROID_PRIVATE_ENROLLMENT_PHASE_OK' "$fixture/instrument-$name.log"
    grep -Fx "INSTRUMENTATION_RESULT: storage_phase=$name" "$fixture/instrument-$name.log"
    grep -Fx "INSTRUMENTATION_RESULT: receipt_state=$expected" "$fixture/instrument-$name.log"
    if [[ "$sendstate" != none ]]; then grep -Fx "INSTRUMENTATION_RESULT: send_state=$sendstate" "$fixture/instrument-$name.log"; fi
    if [[ "$name" == enroll ]]; then grep -Fx 'INSTRUMENTATION_RESULT: enrollment_state=TRIDENT_ANDROID_EXPLICIT_PAIRING_CONFIRMED' "$fixture/instrument-$name.log"; fi
    if [[ "$name" == send_spent_reopen ]]; then grep -Fx "INSTRUMENTATION_RESULT: enrollment_state=TRIDENT_ANDROID_PAIRED_CURSOR_REPLACEMENT_REJECTED" "$fixture/instrument-$name.log"; fi
    if [[ "$name" == send_pair_tamper ]]; then grep -Fx 'INSTRUMENTATION_RESULT: enrollment_state=TRIDENT_ANDROID_PAIRING_TAMPER_REJECTED' "$fixture/instrument-$name.log"; fi
    if [[ "$name" == create || "$name" == backup_reopen ]]; then grep -Fx 'INSTRUMENTATION_RESULT: backup_result=TRIDENT_ANDROID_BACKUP_REHEARSAL_PHASE_OK' "$fixture/instrument-$name.log"; fi
    if [[ "$name" == create ]]; then grep -Fx 'INSTRUMENTATION_RESULT: copy_paste=TRIDENT_ANDROID_SENSITIVE_COPY_PASTE_VERIFIED' "$fixture/instrument-$name.log"; fi
    # Keep log outside the fixture before starting the isolated node harness.
    rm "$fixture/instrument-$name.log"
}
phase create unavailable none
phase backup_reopen unavailable none
adb exec-out run-as "$package" cat no_backup/ci-public-address.txt > "$fixture/public-address.txt"
test -s "$fixture/public-address.txt"
timeout 1200 sudo unshare --net bash -c 'ip link set lo up && exec runuser -u "$1" -- "$2" mobile-native/device-send.cjs "$3"' lab "$(id -un)" "$(command -v node)" "$fixture" &
nodepid=$!
wait_file(){
    local name="$1" count="$2"
    for ((i=0;i<count;i++)); do
      if [[ -s "$fixture/$name" ]]; then return; fi
      if ! kill -0 "$nodepid" 2>/dev/null; then test -s "$fixture/$name"; return; fi
      sleep 1
    done
    test -s "$fixture/$name"
}
wait_file checkpoint-2.json 420
printf 'review\n' > "$fixture/relay-stage"
# Generate two independent disposable leaf certificates in the private fixture,
# only the public DER of the good certificate is provisioned to the device.
(umask 077; for variant in good wrong; do
 openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj "/CN=TRIDENT-Private-Test-$variant" \
   -addext 'subjectAltName=IP:127.0.0.1' -addext 'basicConstraints=critical,CA:TRUE' \
   -keyout "$fixture/tls-$variant.key" -out "$fixture/tls-$variant.crt" >/dev/null 2>&1
done)
node sync-lab/tls-pair/relay.cjs "$fixture" > /tmp/trident-sync-relay.log 2>&1 &
relaypid=$!
for i in {1..20}; do
    kill -0 "$relaypid"
    [[ ! -s "$fixture/pair.json" ]] || break
    sleep 1
done
test -s "$fixture/pair.json"
node sync-lab/enrollment-device/prepare.cjs "$fixture"
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-enrollment-input'" < "$fixture/pair.envelope"
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-enrollment-fingerprint'" < "$fixture/pair.fingerprint"
adb reverse tcp:19473 tcp:19473
adb reverse --list | grep -F 'tcp:19473 tcp:19473'
phase enroll unavailable none
# Enrollment must be local: even the correct pin is not contacted until wallet reopen.
! grep -q "^TRIDENT_SYNC_RELAY_STAGE_" /tmp/trident-sync-relay.log
! grep -q "^TRIDENT_SYNC_RELAY_REJECTED" /tmp/trident-sync-relay.log
# Prove an unauthorized local request cannot queue any transaction.
node sync-lab/tls-pair/probe.cjs "$fixture" unauthorized
test ! -e "$fixture/transaction.json"
phase send_review exact_0.1 consented_prepared
test ! -e "$fixture/transaction.json"
printf 'submit\n' > "$fixture/relay-stage"
phase send_submit exact_0.1 submitted_once
test -s "$fixture/transaction.json"
# Replay the exact public bytes using the paired CI token: idempotent receipt,
# never a second queue entry. No token or transaction is printed.
node sync-lab/tls-pair/probe.cjs "$fixture" duplicate
printf 'pending\n' > "$fixture/relay-stage"
phase send_pending exact_0.1 pending_no_repeat
wait_file checkpoint-3.json 420
wait "$nodepid"; nodepid=""
printf 'forged-before\n' > "$fixture/relay-stage"
phase send_forged_before unavailable pending_no_repeat
printf 'spent\n' > "$fixture/relay-stage"
phase send_spent exact_0 spent_no_repeat
printf 'spent-reopen\n' > "$fixture/relay-stage"
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-enrollment-input'" < "$fixture/pair.envelope"
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-enrollment-fingerprint'" < "$fixture/pair.fingerprint"
phase send_spent_reopen exact_0 spent_no_repeat
phase send_pair_tamper unavailable pending_no_repeat
printf 'wrong-key\n' > "$fixture/relay-stage"
phase send_wrongkey unavailable pending_no_repeat
printf 'rollback\n' > "$fixture/relay-stage"
phase send_forged unavailable pending_no_repeat
# Rotate the relay to an unrelated leaf certificate, without changing pairing.
printf 'tls-wrong\n' > "$fixture/relay-stage"
wait_marker(){
    for i in {1..30}; do
      if grep -Fxq "$1" /tmp/trident-sync-relay.log; then return; fi
      sleep 0.2
    done
    grep -Fxq "$1" /tmp/trident-sync-relay.log
}
wait_marker TRIDENT_TLS_WRONG_CERT_ACTIVE
before="$(grep -c '^TRIDENT_TLS_HANDSHAKE_REJECTED' /tmp/trident-sync-relay.log || true)"
phase send_tls_wrong unavailable pending_no_repeat
after="$(grep -c '^TRIDENT_TLS_HANDSHAKE_REJECTED' /tmp/trident-sync-relay.log || true)"
test "$after" -gt "$before"
! grep -q 'TRIDENT_SYNC_RELAY_STAGE_tls-wrong' /tmp/trident-sync-relay.log
! grep -q '^TRIDENT_SYNC_RELAY_REJECTED' /tmp/trident-sync-relay.log
! grep -q 'TRIDENT_TLS_CONTEXT_SWITCH_FAILED' /tmp/trident-sync-relay.log
printf 'restore\n' > "$fixture/relay-stage"
wait_marker TRIDENT_TLS_PINNED_CERT_RESTORED
phase send_restore exact_0 spent_no_repeat
echo TRIDENT_ANDROID_WRONG_TLS_CERT_REJECTED_BEFORE_APPLICATION_REQUEST
for expected in review_PRIOR_0 review_PRIOR_2 pending_PRIOR_2 forged-before_PRIOR_2 spent_PRIOR_2 spent-reopen_PRIOR_3 wrong-key_PRIOR_3 rollback_PRIOR_3 restore_PRIOR_3; do
    test "$(grep -Fc "TRIDENT_SYNC_RELAY_STAGE_$expected" /tmp/trident-sync-relay.log)" = 1
done
test "$(grep -Fc 'TRIDENT_SYNC_RELAY_STAGE_submit_PRIOR_2' /tmp/trident-sync-relay.log)" = 2
test "$(grep -c '^TRIDENT_SYNC_RELAY_STAGE_' /tmp/trident-sync-relay.log)" = 11
test "$(grep -Fc TRIDENT_TEST_SUBMIT_QUEUED_ONCE /tmp/trident-sync-relay.log)" = 1
test "$(grep -Fc TRIDENT_TEST_SUBMIT_DUPLICATE_SAME_BYTES_NO_REPEAT /tmp/trident-sync-relay.log)" = 1
test "$(grep -Fc TRIDENT_TEST_SUBMIT_UNAUTHORIZED_REJECTED /tmp/trident-sync-relay.log)" = 1
grep '^TRIDENT_TEST_SUBMIT_' /tmp/trident-sync-relay.log
grep '^TRIDENT_SYNC_RELAY_STAGE_' /tmp/trident-sync-relay.log
adb shell pm clear --user "$user" "$package" | grep -Fx Success
echo TRIDENT_ANDROID_INTEGRATED_RECOVERY_PAIRING_SEND_OK
