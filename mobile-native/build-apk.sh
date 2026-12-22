#!/usr/bin/env bash
# Separate developer lab APK; only JNI status from ephemeral native tests.
set -euo pipefail
cd "$(dirname "$0")/.."
test "$(git -C upstream rev-parse HEAD)" = ebfeacf388ebaae1b48bf5e71dc26595e70de749
sdk="${ANDROID_HOME:?Android SDK required}"
toolchain="$sdk/ndk/27.2.12479018/toolchains/llvm/prebuilt/linux-x86_64/bin"
tools="$sdk/build-tools/35.0.0"
platform="$sdk/platforms/android-35/android.jar"
dir="$(mktemp -d)"
trap 'rm -rf "$dir"' EXIT
mkdir -p "$dir/res/drawable-nodpi" "$dir/classes" "$dir/lib/x86_64" "$dir/lib/arm64-v8a"
cp outputs/trident-192.png "$dir/res/drawable-nodpi/trident.png"
cp mobile-native/jni.rs upstream/neptune-wallet/examples/trident_android_jni.rs
# Test-only example declaration; no dependency, lockfile or library modifications.
printf '\n[[example]]\nname = "trident_android_jni"\ncrate-type = ["cdylib"]\n' >> upstream/neptune-wallet/Cargo.toml
for target in x86_64-linux-android aarch64-linux-android; do
    rustup target add "$target"
    if [[ "$target" = x86_64-linux-android ]]; then abi=x86_64; else abi=arm64-v8a; fi
    t="${target//-/_}"
    tu="${t^^}"
    export "CC_$t=$toolchain/${target}26-clang" "CXX_$t=$toolchain/${target}26-clang++" "AR_$t=$toolchain/llvm-ar"
    export "CARGO_TARGET_${tu}_LINKER=$toolchain/${target}26-clang"
    (cd upstream && cargo build --locked -p neptune-wallet --example trident_android_jni --target "$target")
    native="upstream/target/$target/debug/examples/libtrident_android_jni.so"
    "$toolchain/llvm-readelf" -h "$native"
    "$toolchain/llvm-nm" -D "$native" > "$dir/symbols-$abi.txt"
    grep -F 'Java_org_lionsshare_trident_walletlab_WalletLab_nativeSelfTest' "$dir/symbols-$abi.txt"
    cp "$native" "$dir/lib/$abi/"
done
test -z "$(git -C upstream diff --name-only -- Cargo.lock)"
"$tools/aapt2" compile --dir "$dir/res" -o "$dir/res.zip"
"$tools/aapt2" link -I "$platform" --manifest mobile-native/AndroidManifest.xml -o "$dir/app.apk" "$dir/res.zip"
javac --release 8 -classpath "$platform" -d "$dir/classes" mobile-native/WalletLab.java
echo 'Compiled Java class paths:'
find "$dir/classes" -type f -name '*.class' -printf '%P\n' | sort
# WalletLab.java currently compiles a single class; use an explicit path.
# No shell glob or intermediate archive is needed.
classfile="$dir/classes/org/lionshare/trident/walletlab/WalletLab.class"
test -s "$classfile" || { echo 'Expected WalletLab.class missing or empty'; exit 1; }
echo 'Verified WalletLab.class; assembling DEX'
mkdir -p "$dir/dex"
"$tools/d8" --min-api 26 --lib "$platform" --output "$dir/dex" "$classfile" || { echo 'D8 invocation failed'; exit 1; }
echo 'DEX output files:'
find "$dir/dex" -maxdepth 1 -type f -printf '%f (%s bytes)\n'
test -s "$dir/dex/classes.dex" || { echo 'Expected classes.dex missing or empty'; exit 1; }
cp "$dir/dex/classes.dex" "$dir/classes.dex"
echo 'DEX verified; packaging native libraries and signing test APK'
(cd "$dir" && zip -q app.apk classes.dex lib/x86_64/libtrident_android_jni.so lib/arm64-v8a/libtrident_android_jni.so)
"$tools/zipalign" -f 4 "$dir/app.apk" "$dir/aligned.apk"
keytool -genkeypair -keystore "$dir/lab.p12" -storepass android -keypass android -alias lab -keyalg RSA -keysize 2048 -validity 90 -dname "CN=TRIDENT disposable wallet lab"
mkdir -p mobile-native/out
"$tools/apksigner" sign --ks "$dir/lab.p12" --ks-pass pass:android --out mobile-native/out/TRIDENT-Wallet-Lab.apk "$dir/aligned.apk"
"$tools/apksigner" verify --verbose mobile-native/out/TRIDENT-Wallet-Lab.apk
"$tools/aapt2" dump badging mobile-native/out/TRIDENT-Wallet-Lab.apk > "$dir/manifest.txt"
grep -F "package: name='org.lionshare.trident.walletlab'" "$dir/manifest.txt"
if grep '^uses-permission' "$dir/manifest.txt"; then exit 1; fi
(cd mobile-native/out && sha256sum TRIDENT-Wallet-Lab.apk > SHA256SUMS && cat SHA256SUMS)
