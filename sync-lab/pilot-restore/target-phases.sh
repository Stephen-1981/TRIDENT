# Owner's actual two-node worker has finished; both checkpoint snapshots and exact public transaction are present.
for item in public-address.txt blocks-2.json checkpoint-2.json blocks-3.json checkpoint-3.json transaction.json; do test -s "$fixture/$item"; done
adb shell "run-as $restorepkg sh -c 'umask 077; cat > no_backup/ci-restore-address.txt'" < "$fixture/public-address.txt"
for item in blocks-2.json checkpoint-2.json blocks-3.json checkpoint-3.json transaction.json; do
  adb shell "run-as $restorepkg sh -c 'umask 077; cat > no_backup/ci-restore-$item'" < "$fixture/$item"
done
for restorephase in fresh_restore fresh_restore_reopen; do
  adb shell am force-stop --user "$user" "$restorepkg"
  timeout 120 adb shell am instrument --user "$user" -w -r -e storage_phase "$restorephase" "$restorepkg.test/org.lionshare.trident.walletlab.WalletLabInstrumentation" | tr -d '\r' | tee "$fixture/$restorephase.log"
  grep -Fx 'INSTRUMENTATION_CODE: -1' "$fixture/$restorephase.log"
  grep -Fx "INSTRUMENTATION_RESULT: storage_phase=$restorephase" "$fixture/$restorephase.log"
  grep -Fx 'INSTRUMENTATION_RESULT: restore_result=TRIDENT_FRESH_VAULT_ADDRESS_SNAPSHOTS_AND_EXACT_SPEND_OK' "$fixture/$restorephase.log"
  if [[ "$restorephase" == fresh_restore ]]; then
    grep -Fx 'INSTRUMENTATION_RESULT: restore_ui=TRIDENT_NATIVE_CANCEL_FOCUS_PARTIAL_MISMATCH_RESTORE_OK' "$fixture/$restorephase.log"
  fi
  rm "$fixture/$restorephase.log"
done
adb shell pm clear --user "$user" "$restorepkg" | grep -Fx Success
echo TRIDENT_OWNER_FRESH_RESTORE_BOTH_SNAPSHOTS_AND_SPEND_OK
