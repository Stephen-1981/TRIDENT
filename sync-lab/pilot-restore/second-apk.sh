# Second app identity, same Java/JNI bytes and independent Android sandbox.
sed -i 's/org.lionshare.trident.walletpilot/org.lionshare.trident.walletrestoretarget/g' "$project/build.gradle"
gradle --no-daemon --stacktrace --console=plain -p "$project" clean assembleDebug assembleDebugAndroidTest
mapfile -t targets < <(find "$project/build/outputs/apk/debug" -maxdepth 1 -type f -name '*.apk')
mapfile -t target_tests < <(find "$project/build/outputs/apk/androidTest/debug" -maxdepth 1 -type f -name '*.apk')
test "${#targets[@]}" -eq 1 && test "${#target_tests[@]}" -eq 1
cp "${targets[0]}" mobile-native/out/TRIDENT-Restore-Target.apk
cp "${target_tests[0]}" mobile-native/out/TRIDENT-Restore-Target-Test.apk
"$tools/apksigner" verify mobile-native/out/TRIDENT-Restore-Target.apk
"$tools/apksigner" verify mobile-native/out/TRIDENT-Restore-Target-Test.apk
"$tools/zipalign" -c -P 16 -v 4 mobile-native/out/TRIDENT-Restore-Target.apk
python3 mobile-native/verify-elf-alignment.py mobile-native/out/TRIDENT-Restore-Target.apk
"$tools/aapt2" dump badging mobile-native/out/TRIDENT-Restore-Target.apk > "$dir/target-manifest.txt"
grep -F "package: name='org.lionshare.trident.walletrestoretarget'" "$dir/target-manifest.txt"
grep -F "launchable-activity: name='org.lionshare.trident.walletlab.PilotVoyage'" "$dir/target-manifest.txt"
test "$(grep '^uses-permission' "$dir/target-manifest.txt")" = "uses-permission: name='android.permission.INTERNET'"
for abi in arm64-v8a x86_64; do
  cmp <(unzip -p mobile-native/out/TRIDENT-Wallet-Lab.apk "lib/$abi/libtrident_android_jni.so") <(unzip -p mobile-native/out/TRIDENT-Restore-Target.apk "lib/$abi/libtrident_android_jni.so")
done
dex_classes mobile-native/out/TRIDENT-Restore-Target.apk "$dir/target-classes.txt"
grep -F "'Lorg/lionshare/trident/walletlab/WalletLab;'" "$dir/target-classes.txt"
if grep -F "'Lorg/lionshare/trident/walletlab/WalletLabInstrumentation;'" "$dir/target-classes.txt"; then exit 1; fi
dex_classes mobile-native/out/TRIDENT-Restore-Target-Test.apk "$dir/target-test-classes.txt"
grep -F "'Lorg/lionshare/trident/walletlab/WalletLabInstrumentation;'" "$dir/target-test-classes.txt"
echo TRIDENT_RESTORE_TWO_PACKAGES_SAME_NATIVE_BYTES
