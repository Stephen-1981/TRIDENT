#!/usr/bin/env bash
# Separate developer lab APK; only JNI status from ephemeral native tests.
set -euo pipefail
cd "$(dirname "$0")/.."
test "$(git -C upstream rev-parse HEAD)" = ebfeacf388ebaae1b48bf5e71dc26595e70de749
sdk="${ANDROID_HOME:?Android SDK required}"
toolchain="$sdk/ndk/27.2.12479018/toolchains/llvm/prebuilt/linux-x86_64/bin"
tools="$sdk/build-tools/35.0.0"
dir="$(mktemp -d)"
trap 'rm -rf "$dir"' EXIT
python3 mobile-native/verify-package.py
mkdir -p "$dir/lib/x86_64" "$dir/lib/arm64-v8a"
mkdir -p upstream/neptune-rpc/api/examples
cp mobile-native/jni.rs upstream/neptune-rpc/api/examples/trident_android_jni.rs
# Test-only example declaration and a direct dependency already pinned in the upstream lock.
printf '\n[[example]]\nname = "trident_android_jni"\ncrate-type = ["cdylib"]\n' >> upstream/neptune-rpc/api/Cargo.toml
python3 mobile-native/prepare-jni.py
cp upstream/Cargo.lock "$dir/expected-lab-lock"
for target in x86_64-linux-android aarch64-linux-android; do
    rustup target add "$target"
    if [[ "$target" = x86_64-linux-android ]]; then abi=x86_64; else abi=arm64-v8a; fi
    t="${target//-/_}"
    tu="${t^^}"
    export "CC_$t=$toolchain/${target}26-clang" "CXX_$t=$toolchain/${target}26-clang++" "AR_$t=$toolchain/llvm-ar"
    export "CARGO_TARGET_${tu}_LINKER=$toolchain/${target}26-clang"
    # NDK r27 needs explicit 16 KiB link alignment for recent Android devices.
    (cd upstream && cargo rustc --locked -p neptune-rpc-api --example trident_android_jni --target "$target" -- \
      -C link-arg=-Wl,-z,max-page-size=16384 -C link-arg=-Wl,-z,common-page-size=16384)
    native="upstream/target/$target/debug/examples/libtrident_android_jni.so"
    "$toolchain/llvm-readelf" -h "$native"
    "$toolchain/llvm-nm" -D "$native" > "$dir/symbols-$abi.txt"
    grep -F 'Java_org_lionshare_trident_walletlab_WalletLab_nativeSelfTest' "$dir/symbols-$abi.txt"
    grep -F 'Java_org_lionshare_trident_walletlab_WalletLab_nativeFingerprint' "$dir/symbols-$abi.txt"
    grep -F 'Java_org_lionshare_trident_walletlab_WalletLab_nativeReceiveAddress' "$dir/symbols-$abi.txt"
    grep -F 'Java_org_lionshare_trident_walletlab_WalletLab_nativeScanReceipt' "$dir/symbols-$abi.txt"
    grep -F 'Java_org_lionshare_trident_walletlab_WalletLab_nativeBuildTestSend' "$dir/symbols-$abi.txt"
    grep -F 'Java_org_lionshare_trident_walletlab_WalletLab_nativeVerifyTestSendInclusion' "$dir/symbols-$abi.txt"
    cp "$native" "$dir/lib/$abi/"
done
cmp upstream/Cargo.lock "$dir/expected-lab-lock"
echo TRIDENT_JNI_LOCK_NO_TRANSITIVE_CHANGES
echo 'Assemble disposable Wallet Lab with pinned Android Gradle Plugin'
project="$dir/gradle-wallet-lab"
mkdir -p "$project/src/main/java/org/lionshare/trident/walletlab" "$project/src/main/res/drawable-nodpi" "$project/src/main/jniLibs"
cp mobile-native/settings.gradle mobile-native/build.gradle "$project/"
cp mobile-native/WalletLab.java mobile-native/LabVault.java "$project/src/main/java/org/lionshare/trident/walletlab/"
mkdir -p "$project/src/androidTest/java/org/lionshare/trident/walletlab"
cp mobile-native/WalletLabInstrumentation.java "$project/src/androidTest/java/org/lionshare/trident/walletlab/"
cp mobile-native/AndroidManifest.xml "$project/src/main/"
cp outputs/trident-192.png "$project/src/main/res/drawable-nodpi/trident.png"
cp -R "$dir/lib/." "$project/src/main/jniLibs/"
gradle --no-daemon --stacktrace --console=plain -p "$project" assembleDebug assembleDebugAndroidTest
apk="$project/build/outputs/apk/debug/gradle-wallet-lab-debug.apk"
if [[ ! -s "$apk" ]]; then
  echo 'Checking actual Gradle output location:'
  find "$project/build/outputs/apk" -type f -name '*.apk' -printf '%P (%s bytes)\n'
  mapfile -t candidates < <(find "$project/build/outputs/apk/debug" -maxdepth 1 -type f -name '*.apk')
  test "${#candidates[@]}" -eq 1
  apk="${candidates[0]}"
fi
test -s "$apk"
mkdir -p mobile-native/out
cp "$apk" mobile-native/out/TRIDENT-Wallet-Lab.apk
"$tools/apksigner" verify --verbose mobile-native/out/TRIDENT-Wallet-Lab.apk
"$tools/zipalign" -c -P 16 -v 4 mobile-native/out/TRIDENT-Wallet-Lab.apk
python3 mobile-native/verify-elf-alignment.py mobile-native/out/TRIDENT-Wallet-Lab.apk
"$tools/aapt2" dump badging mobile-native/out/TRIDENT-Wallet-Lab.apk > "$dir/manifest.txt"
grep -F "package: name='org.lionshare.trident.walletlab'" "$dir/manifest.txt"
grep -F "launchable-activity: name='org.lionshare.trident.walletlab.WalletLab'" "$dir/manifest.txt"
if grep '^uses-permission' "$dir/manifest.txt"; then exit 1; fi
unzip -Z1 mobile-native/out/TRIDENT-Wallet-Lab.apk > "$dir/apk-entries.txt"
grep -Fx classes.dex "$dir/apk-entries.txt"
# A DEX entry alone is not proof that the Activity is defined inside it.
dex_classes() {
  local apk="$1" out="$2" entry
  unzip -Z1 "$apk" | grep -E '^classes([0-9]+)?\.dex$' > "$dir/dex-entries.txt"
  : > "$out"
  while IFS= read -r entry; do
    unzip -p "$apk" "$entry" > "$dir/check.dex"
    "$tools/dexdump" "$dir/check.dex" > "$dir/dexdump.txt"
    grep 'Class descriptor' "$dir/dexdump.txt" >> "$out"
  done < "$dir/dex-entries.txt"
  cat "$out"
}
dex_classes mobile-native/out/TRIDENT-Wallet-Lab.apk "$dir/app-classes.txt"
grep -F "'Lorg/lionshare/trident/walletlab/WalletLab;'" "$dir/app-classes.txt"
if grep -F "'Lorg/lionshare/trident/walletlab/WalletLabInstrumentation;'" "$dir/app-classes.txt"; then exit 1; fi
echo 'TRIDENT_APK_ACTIVITY_CLASS_DEFINED'
grep -Fx lib/x86_64/libtrident_android_jni.so "$dir/apk-entries.txt"
grep -Fx lib/arm64-v8a/libtrident_android_jni.so "$dir/apk-entries.txt"
(cd mobile-native/out && sha256sum TRIDENT-Wallet-Lab.apk > SHA256SUMS && cat SHA256SUMS)
# Instrumentation is built separately, never shipped in the lab artifact.
mapfile -t test_apks < <(find "$project/build/outputs/apk/androidTest/debug" -maxdepth 1 -type f -name '*.apk')
test "${#test_apks[@]}" -eq 1
test -s "${test_apks[0]}"
cp "${test_apks[0]}" mobile-native/out/TRIDENT-Wallet-Lab-Test.apk
"$tools/apksigner" verify mobile-native/out/TRIDENT-Wallet-Lab-Test.apk
dex_classes mobile-native/out/TRIDENT-Wallet-Lab-Test.apk "$dir/test-classes.txt"
grep -F "'Lorg/lionshare/trident/walletlab/WalletLabInstrumentation;'" "$dir/test-classes.txt"
