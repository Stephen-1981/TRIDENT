#!/usr/bin/env python3
"""Append focused fresh target restore verification to generated canonical pilot. CI only."""
from pathlib import Path
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native";source=root/"sync-lab"/"pilot-restore"
def change(path,old,new):
    p=root/path;s=p.read_text();assert s.count(old)==1,(path,old[:80],s.count(old));p.write_text(s.replace(old,new))
def append_java(name,part):
    p=mobile/name;s=p.read_text();assert s.rstrip().endswith("}")
    p.write_text(s.rstrip()[:-1]+"\n"+(source/part).read_text()+"\n}\n")
assert "org.lionshare.trident.walletpilot" in (mobile/"build.gradle").read_text()
assert "pilotSection" in (mobile/"WalletLab.java").read_text()
append_java("LabVault.java","vault-restore.java")
p=mobile/"jni.rs";p.write_text(p.read_text()+"\n"+(source/"restore.rs").read_text())
change("mobile-native/WalletLab.java","    static native boolean nativeVerifyBackupPhrase(byte[] seed,byte[] entered);","    static native boolean nativeVerifyBackupPhrase(byte[] seed,byte[] entered);\n    static native boolean nativeRestoreFixtureSeed(byte[] entered,byte[] expected,byte[] out);")
change("mobile-native/verify-package.py",'"nativeBackupPhrase","nativeVerifyBackupPhrase")','"nativeBackupPhrase","nativeVerifyBackupPhrase","nativeRestoreFixtureSeed")')
change("mobile-native/build-apk.sh",'    cp "$native" "$dir/lib/$abi/"','    grep -F "Java_org_lionshare_trident_walletlab_WalletLab_nativeRestoreFixtureSeed" "$dir/symbols-$abi.txt"\n    cp "$native" "$dir/lib/$abi/"')
p=mobile/"build-apk.sh";p.write_text(p.read_text()+"\n"+(source/"second-apk.sh").read_text())
p=mobile/"WalletLabInstrumentation.java";s=p.read_text()
needle="    @Override public void onStart() {"
assert s.count(needle)==1
s=s.replace(needle,(source/"restore-test.java").read_text()+"\n"+needle)
needle='            if("shell_nav".equals(phaseName)){'
assert s.count(needle)==1
s=s.replace(needle,'''            if("fresh_restore".equals(phaseName)||"fresh_restore_reopen".equals(phaseName)||"fresh_restore_cleanup".equals(phaseName)){
                restoreTarget(result);finish(Activity.RESULT_OK,result);return;
            }
'''+needle)
needle='            if(pairedBefore!=null)require(Arrays.equals(pairedBefore,Files.readAllBytes(encrypted.toPath())),"pair ciphertext changed");'
assert s.count(needle)==1
s=s.replace(needle,needle+'''
            if("send_restore".equals(phaseName)){
                pairStage="fresh_source_copy";awaitFocus(lab);show(lab);String words=awaitWords(lab);
                click(lab,"Copy test recovery words");assertCopied(lab,words);click(lab,"Hide words");
                require(value(lab,"backup-words").isEmpty()&&Arrays.equals(before,Files.readAllBytes(record.toPath())),"source backup changed");
                result.putString("restore_source","TRIDENT_OWNER_DISPOSABLE_SOURCE_CLIP_READY");
            }
''')
p.write_text(s)
p=root/"sync-lab"/"owner-pilot"/"check.sh";s=p.read_text()
needle='phase send_restore exact_0 spent_no_repeat'
assert s.count(needle)==1
# Keep initial shell navigation identical to the verified one-package run.
# Install the target before creating or copying the source wallet.
before='phase create unavailable none'
assert s.count(before)==1
s=s.replace(before,(source/"install-target.sh").read_text()+"\n"+before)
# Use fixture height2/3 exported by already independent owner worker. No extra funding.
phase=(source/"target-phases.sh").read_text()
anchor="for restorephase in fresh_restore fresh_restore_reopen; do"
assert phase.count(anchor)==1
pos=phase.index(anchor)
s=s.replace(needle,phase[:pos]+needle+"\n"+phase[pos:])
needle='    # Keep log outside the fixture before starting the isolated node harness.'
assert s.count(needle)==1
s=s.replace(needle,'''    if [[ "$name" == send_restore ]]; then grep -Fx 'INSTRUMENTATION_RESULT: restore_source=TRIDENT_OWNER_DISPOSABLE_SOURCE_CLIP_READY' "$fixture/instrument-$name.log"; fi
'''+needle)
needle='    local rc=$?\n'
assert s.count(needle)==1
s=s.replace(needle,needle+'''    # Failure-only cleanup, before disposing the disposable emulator; never inspect clip content.
    if [[ "$rc" != 0 && -n "${restorepkg:-}" ]]; then
        timeout 10 adb shell am force-stop --user "$user" "$restorepkg" >/dev/null 2>&1 || true
        timeout 30 adb shell am instrument --user "$user" -w -r -e storage_phase fresh_restore_cleanup "$restorepkg.test/org.lionshare.trident.walletlab.WalletLabInstrumentation" >/dev/null 2>&1 || true
        timeout 15 adb shell pm clear --user "$user" "$restorepkg" >/dev/null 2>&1 || true
    fi
''')
p.write_text(s)
print("TRIDENT_CANONICAL_OWNER_FRESH_RESTORE_APPENDED")
