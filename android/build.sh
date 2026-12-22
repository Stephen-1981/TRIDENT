#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
sdk="${ANDROID_HOME:?Set ANDROID_HOME}"
tools="$sdk/build-tools/35.0.0"
platform="$sdk/platforms/android-35/android.jar"
node build.cjs
node --test work/test.cjs work/receipts.test.cjs
node android/prepare.cjs
cd android/out
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
mkdir -p "$dir/res/drawable-nodpi" "$dir/classes"
cp ../../outputs/trident-192.png "$dir/res/drawable-nodpi/trident.png"
"$tools/aapt2" compile --dir "$dir/res" -o "$dir/res.zip"
"$tools/aapt2" link -I "$platform" --manifest ../AndroidManifest.xml -A assets -o "$dir/app.apk" "$dir/res.zip"
javac --release 8 -classpath "$platform" -d "$dir/classes" ../Voyage.java ../Cards.java
"$tools/d8" --min-api 26 --lib "$platform" --output "$dir" "$dir"/classes/org/lionsshare/trident/demo5/*.class
(cd "$dir" && zip -q app.apk classes.dex)
"$tools/zipalign" -f 4 "$dir/app.apk" "$dir/aligned.apk"
keytool -genkeypair -keystore "$dir/demo.p12" -storepass android -keypass android -alias demo -keyalg RSA -keysize 2048 -validity 90 -dname "CN=TRIDENT disposable demo"
"$tools/apksigner" sign --ks "$dir/demo.p12" --ks-pass pass:android --out TRIDENT-demo.apk "$dir/aligned.apk"
"$tools/apksigner" verify --verbose TRIDENT-demo.apk
"$tools/aapt2" dump badging TRIDENT-demo.apk > "$dir/manifest.txt"
grep -F "package: name='org.lionsshare.trident.demo5'" "$dir/manifest.txt"
if grep '^uses-permission' "$dir/manifest.txt"; then exit 1; fi
sha256sum TRIDENT-demo.apk > SHA256SUMS
cat SHA256SUMS
