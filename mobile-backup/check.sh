#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
image="system-images;android-35;google_apis;x86_64"
sdkmanager "emulator" "$image" > /tmp/trident-backup-sdk.log
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd -n trident-backup -k "$image" -d pixel_5 -p "$ANDROID_AVD_HOME/trident-backup.avd"
printf 'avd.ini.encoding=UTF-8\npath=%s/trident-backup.avd\ntarget=android-35\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/trident-backup.ini"
sudo chown "$(whoami)" /dev/kvm
emulator -avd trident-backup -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader > /tmp/trident-backup-emulator.log 2>&1 &
pid=$!
fixture="$(mktemp -d /tmp/trident-backup-preview-XXXXXXXX)"
nodepid=""; relaypid=""
cleanup(){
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
package=org.lionshare.trident.walletcopy
user="$(adb shell am get-current-user | tr -d '\r')"
[[ "$user" =~ ^[0-9]+$ ]]
adb install --user "$user" mobile-native/out/TRIDENT-Wallet-Lab.apk
adb install --user "$user" mobile-native/out/TRIDENT-Wallet-Lab-Test.apk
installed="$(adb shell pm path --user "$user" "$package" | tr -d '\r')"
[[ "$installed" == package:* && "$installed" != *$'\n'* ]]
verified=false
for attempt in 1 2 3; do
    rm -f "$fixture/installed.apk"
    if timeout 60 adb pull "${installed#package:}" "$fixture/installed.apk" &&
       cmp -s mobile-native/out/TRIDENT-Wallet-Lab.apk "$fixture/installed.apk"; then
        verified=true; break
    fi
    echo "TRIDENT_BACKUP_APK_PULL_RETRY_$attempt"
    sleep 2
done
test "$verified" = true
rm "$fixture/installed.apk"
echo TRIDENT_BACKUP_INSTALLED_APK_BYTES_MATCH
runner="$package.test/org.lionshare.trident.walletlab.WalletLabInstrumentation"
adb shell pm list instrumentation | grep -F "$runner"
for phase in create reopen; do
    adb shell am force-stop --user "$user" "$package"
    timeout 90 adb shell am instrument --user "$user" -w -r -e storage_phase "$phase" "$runner" | tr -d '\r' | tee "$fixture/instrument-$phase.log"
    grep -Fx 'INSTRUMENTATION_CODE: -1' "$fixture/instrument-$phase.log"
    grep -Fx 'INSTRUMENTATION_RESULT: backup_result=TRIDENT_ANDROID_BACKUP_REHEARSAL_PHASE_OK' "$fixture/instrument-$phase.log"
    grep -Fx "INSTRUMENTATION_RESULT: phase=$phase" "$fixture/instrument-$phase.log"
    if [[ "$phase" == create ]]; then grep -Fx "INSTRUMENTATION_RESULT: copy_paste=TRIDENT_ANDROID_SENSITIVE_COPY_PASTE_VERIFIED" "$fixture/instrument-$phase.log"; fi
done
adb shell pm clear --user "$user" "$package" | grep -Fx Success
echo TRIDENT_ANDROID_OFFLINE_WALLET_BACKUP_WRONG_PHRASE_RECOVERY_REOPEN_PAUSE_OK
mkdir -p mobile-backup/out
cp mobile-native/out/TRIDENT-Wallet-Lab.apk mobile-backup/out/TRIDENT-Test-Wallet-Copy.apk
(cd mobile-backup/out && sha256sum TRIDENT-Test-Wallet-Copy.apk > SHA256SUMS)
