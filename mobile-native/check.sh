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
