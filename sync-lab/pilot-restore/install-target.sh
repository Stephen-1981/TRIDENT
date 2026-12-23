restorepkg=org.lionshare.trident.walletrestoretarget
adb install --user "$user" mobile-native/out/TRIDENT-Restore-Target.apk
adb install --user "$user" mobile-native/out/TRIDENT-Restore-Target-Test.apk
restorepath="$(adb shell pm path --user "$user" "$restorepkg" | tr -d '\r')"
[[ "$restorepath" == package:* && "$restorepath" != *$'\n'* ]]
restorematches=false
for attempt in 1 2 3; do
  rm -f "$fixture/restore-installed.apk"
  if timeout 60 adb pull "${restorepath#package:}" "$fixture/restore-installed.apk" && cmp -s mobile-native/out/TRIDENT-Restore-Target.apk "$fixture/restore-installed.apk"; then restorematches=true; break; fi
  sleep 2
done
test "$restorematches" = true
rm "$fixture/restore-installed.apk"
echo TRIDENT_RESTORE_TARGET_EXACT_APK_MATCH
adb shell pm list instrumentation | grep -F "instrumentation:$restorepkg.test/org.lionshare.trident.walletlab.WalletLabInstrumentation (target=$restorepkg)"
adb shell "run-as $restorepkg mkdir -p no_backup"
