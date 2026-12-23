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
sessionpid=""
ownerlog="$(mktemp /tmp/trident-owner-log-XXXXXXXX)"
cleanup(){
    local rc=$?
    timeout 15 adb shell 'rm -f /sdcard/Download/trident-qa-pair.bin /sdcard/Download/trident-qa-invalid.bin /sdcard/Download/trident-qa-oversize.bin' >/dev/null 2>&1 || true
    adb reverse --remove tcp:19473 >/dev/null 2>&1 || true
    if [[ -n "$sessionpid" ]]; then kill "$sessionpid" 2>/dev/null || true; wait "$sessionpid" 2>/dev/null || true; fi
    if [[ "$rc" != 0 ]]; then grep -E "^TRIDENT_(OWNER_|INTEGRATED_SYNC_INDEPENDENT_NODE_BYTES_HEIGHT_|ANDROID_SEND_EXACT_RECIPIENT_MEMPOOL|ANDROID_ORIGINATED_REGTEST_SEND_CONFIRMED_0_09000000)|^Device confirmation (observation|node [ab] log category|node [ab]):|^Mobile regtest fixture stopped at (confirm Android-created transaction|fund sender|independent peer readiness|await public Android-generated transaction|export canonical wallet blocks at [23])" "$ownerlog" || true; fi
    rm -f "$ownerlog"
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
# boot_completed can precede registration of Android's phone service.
ready=0
for i in {1..30}; do
    kill -0 "$pid"
    if adb shell service check phone | grep -Fq 'Service phone: found' && adb shell service check connectivity | grep -Fq 'Service connectivity: found'; then
        ready=1
        break
    fi
    sleep 2
done
test "$ready" = 1
echo TRIDENT_OWNER_ANDROID_SERVICES_READY
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
adb shell input keyevent 82
adb shell wm dismiss-keyguard
package=org.lionshare.trident.walletpilot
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
    if [[ "$name" == shell_nav ]]; then
        # Disposable emulator only: wake immediately before the real touch
        # phase, not just before APK installation. Keep it awake on power.
        timeout 10 adb shell svc power stayon true >/dev/null
        timeout 10 adb shell settings --user "$user" put system screen_off_timeout 600000 >/dev/null
        timeout 10 adb shell input keyevent KEYCODE_WAKEUP >/dev/null
        timeout 10 adb shell wm dismiss-keyguard >/dev/null
        timeout 10 adb shell input keyevent KEYCODE_HOME >/dev/null
        sleep 5
        echo TRIDENT_ANDROID_SHELL_WAKE_REQUESTED
    fi
    local limit=90; [[ "$name" != enroll ]] || limit=180
    timeout "$limit" adb shell am instrument --user "$user" -w -r -e storage_phase "$name" "$runner" | tr -d '\r' | tee "$fixture/instrument-$name.log"
    # One fresh start only for a pre-wallet focus failure. Preserve the first log.
    # Never retry wallet creation, pairing, signing, submission or restore.
    if [[ "$name" == shell_nav ]] &&
       grep -Fq 'shell_nav / pilot_home_capture_focus_decor_visible_unfocused_other_window / backup-start / AssertionError' "$fixture/instrument-$name.log"; then
        echo TRIDENT_PRE_WALLET_HOME_FOCUS_RETRY
        cp "$fixture/instrument-$name.log" "$fixture/first-home-focus.log"
        timeout 10 adb shell am force-stop --user "$user" "$package"
        timeout 10 adb shell input keyevent KEYCODE_HOME >/dev/null
        sleep 8
        timeout "$limit" adb shell am instrument --user "$user" -w -r -e storage_phase "$name" "$runner" | tr -d '\r' | tee "$fixture/instrument-$name.log"
    fi
    grep -Fx 'INSTRUMENTATION_CODE: -1' "$fixture/instrument-$name.log"
    grep -Fx 'INSTRUMENTATION_RESULT: sync_result=TRIDENT_ANDROID_PRIVATE_ENROLLMENT_PHASE_OK' "$fixture/instrument-$name.log"
    grep -Fx "INSTRUMENTATION_RESULT: storage_phase=$name" "$fixture/instrument-$name.log"
    grep -Fx "INSTRUMENTATION_RESULT: receipt_state=$expected" "$fixture/instrument-$name.log"
    if [[ "$sendstate" != none ]]; then grep -Fx "INSTRUMENTATION_RESULT: send_state=$sendstate" "$fixture/instrument-$name.log"; fi
    if [[ "$name" == enroll ]]; then grep -Fx 'INSTRUMENTATION_RESULT: enrollment_state=TRIDENT_ANDROID_EXPLICIT_PAIRING_CONFIRMED' "$fixture/instrument-$name.log"; fi
    if [[ "$name" == send_spent_reopen ]]; then grep -Fx "INSTRUMENTATION_RESULT: enrollment_state=TRIDENT_ANDROID_PAIRED_CURSOR_REPLACEMENT_REJECTED" "$fixture/instrument-$name.log"; fi
    if [[ "$name" == send_pair_tamper ]]; then grep -Fx 'INSTRUMENTATION_RESULT: enrollment_state=TRIDENT_ANDROID_PAIRING_TAMPER_REJECTED' "$fixture/instrument-$name.log"; fi
    if [[ "$name" == create || "$name" == backup_reopen ]]; then grep -Fx 'INSTRUMENTATION_RESULT: backup_result=TRIDENT_ANDROID_BACKUP_REHEARSAL_PHASE_OK' "$fixture/instrument-$name.log"; fi
    if [[ "$name" == create ]]; then grep -Fx 'INSTRUMENTATION_RESULT: paper_backup=TRIDENT_MANUAL_ENTRY_AND_FOCUS_REDACTION_OK' "$fixture/instrument-$name.log"; fi
    if [[ "$name" == create ]]; then grep -Fx 'INSTRUMENTATION_RESULT: clipboard=TRIDENT_CONSENT_COPY_PASTE_CLEAR_AND_REPLACEMENT_OK' "$fixture/instrument-$name.log"; fi
    if [[ "$name" == enroll ]]; then grep -Fx 'INSTRUMENTATION_RESULT: picker_result=TRIDENT_ANDROID_REAL_DOCUMENT_PICKER_OK' "$fixture/instrument-$name.log"; fi
    if [[ "$name" == enroll ]]; then grep -Fx 'INSTRUMENTATION_RESULT: expiry_state=TRIDENT_ANDROID_EXPIRED_PAIRING_NETWORK_BLOCKED' "$fixture/instrument-$name.log"; fi
    # Keep log outside the fixture before starting the isolated node harness.
    rm "$fixture/instrument-$name.log"
}
phase create unavailable none
phase backup_reopen unavailable none
adb exec-out run-as "$package" cat no_backup/ci-public-address.txt > "$fixture/public-address.txt"
test -s "$fixture/public-address.txt"
# Use the same supervisor as the local owner (not a staged CI relay).
bash sync-lab/owner-service/session-runner.sh "$fixture" > "$ownerlog" 2>&1 &
sessionpid=$!
wait_file(){
    local name="$1" count="$2"
    for ((i=0;i<count;i++)); do
        if [[ -s "$fixture/$name" ]]; then return 0; fi
        if ! kill -0 "$sessionpid"; then echo TRIDENT_OWNER_WAIT_SESSION_EXITED; return 1; fi
        sleep 1
    done
    test -s "$fixture/$name"
}
wait_file pair.envelope 450
wait_file pair.fingerprint 20
# Real DocumentsUI path: only disposable envelope in local shared Downloads.
# The independent fingerprint remains in app-private test storage.
adb shell 'mkdir -p /sdcard/Download && rm -f /sdcard/Download/trident-qa-pair.bin /sdcard/Download/trident-qa-invalid.bin /sdcard/Download/trident-qa-oversize.bin'
printf '\000' > "$fixture/picker-invalid.bin"
head -c 32769 /dev/zero > "$fixture/picker-oversize.bin"
adb push "$fixture/pair.envelope" /sdcard/Download/trident-qa-pair.bin
adb push "$fixture/picker-invalid.bin" /sdcard/Download/trident-qa-invalid.bin
adb push "$fixture/picker-oversize.bin" /sdcard/Download/trident-qa-oversize.bin
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-enrollment-fingerprint'" < "$fixture/pair.fingerprint"
adb reverse tcp:19473 tcp:19473
adb reverse --list | grep -F 'tcp:19473 tcp:19473'
phase enroll unavailable none
adb shell 'rm -f /sdcard/Download/trident-qa-pair.bin /sdcard/Download/trident-qa-invalid.bin /sdcard/Download/trident-qa-oversize.bin'
! grep -q '^TRIDENT_OWNER_CHECKPOINT_' "$ownerlog"
! grep -q '^TRIDENT_OWNER_SUBMIT_' "$ownerlog"
node sync-lab/owner-service/probe.cjs "$fixture" unauthorized
test ! -e "$fixture/transaction.json"
phase send_review exact_0.1 consented_prepared
test ! -e "$fixture/transaction.json"
phase send_submit exact_0.1 submitted_once
test -s "$fixture/transaction.json"
# The worker may advance immediately; unlike staged CI, do not assume
# pending checkpoint height 2 after submission. Verify actual final state.
node sync-lab/owner-service/probe.cjs "$fixture" duplicate
node sync-lab/owner-service/probe.cjs "$fixture" different
wait_file session.frozen 420
test -s "$fixture/checkpoint-3.json"
grep -Fx TRIDENT_INTEGRATED_SYNC_INDEPENDENT_NODE_BYTES_HEIGHT_2 "$ownerlog"
grep -Fx TRIDENT_INTEGRATED_SYNC_INDEPENDENT_NODE_BYTES_HEIGHT_3 "$ownerlog"
grep -Fx TRIDENT_ANDROID_SEND_EXACT_RECIPIENT_MEMPOOL "$ownerlog"
grep -Fx TRIDENT_ANDROID_ORIGINATED_REGTEST_SEND_CONFIRMED_0_09000000 "$ownerlog"
grep -Fx TRIDENT_OWNER_WORKER_FINISHED_FROZEN "$ownerlog"
phase send_spent exact_0 spent_no_repeat
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-enrollment-input'" < "$fixture/pair.envelope"
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-enrollment-fingerprint'" < "$fixture/pair.fingerprint"
phase send_spent_reopen exact_0 spent_no_repeat
phase send_pair_tamper unavailable pending_no_repeat
phase send_restore exact_0 spent_no_repeat
node sync-lab/owner-service/probe.cjs "$fixture" duplicate
test "$(grep -Fc 'TRIDENT_OWNER_SUBMIT_QUEUED_ONCE' "$ownerlog")" = 1
test "$(grep -Fc 'TRIDENT_OWNER_SUBMIT_DUPLICATE' "$ownerlog")" = 2
test "$(grep -Fc 'TRIDENT_OWNER_SUBMIT_UNAUTHORIZED' "$ownerlog")" = 1
test "$(grep -Fc 'TRIDENT_OWNER_CHECKPOINT_2_PRIOR_0' "$ownerlog")" = 1
test "$(grep -Fc 'TRIDENT_OWNER_CHECKPOINT_2_PRIOR_2' "$ownerlog")" = 3
test "$(grep -Fc 'TRIDENT_OWNER_CHECKPOINT_3_PRIOR_2' "$ownerlog")" = 1
test "$(grep -Fc 'TRIDENT_OWNER_CHECKPOINT_3_PRIOR_3' "$ownerlog")" = 2
adb shell pm clear --user "$user" "$package" | grep -Fx Success
# Normal owner Ctrl+C/TERM-style stop: supervisor must close relay and delete
# session fixture. The worker already exited successfully (PID namespace).
kill -TERM "$sessionpid"
wait "$sessionpid"; sessionpid=""
grep -Fx TRIDENT_OWNER_SESSION_DISPOSED "$ownerlog"
test ! -e "$fixture"
adb reverse --remove tcp:19473
! adb reverse --list | grep -Fq 'tcp:19473 tcp:19473'
node -e 'const s=require("node:net").connect(19473,"127.0.0.1");s.setTimeout(2000);s.on("connect",()=>{s.destroy();process.exitCode=1});s.on("timeout",()=>{s.destroy();process.exitCode=1});s.on("error",e=>{if(e.code!=="ECONNREFUSED")process.exitCode=1})'
echo TRIDENT_ANDROID_OWNER_PILOT_RECOVERY_PICKER_LIFECYCLE_OK
