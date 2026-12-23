#!/usr/bin/env python3
"""Disposable protected-wallet genuine proof experiment, never a network wallet."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
mobile=root/"mobile-native"
def change(name, old, new):
    p=mobile/name;s=p.read_text()
    assert s.count(old)==1,(name,old[:80],s.count(old))
    p.write_text(s.replace(old,new))
p=mobile/"jni.rs";s=p.read_text()
start=s.index("    // Regtest consensus uses mock proofs.")
end=s.index("\n}\n}",start)
collection=(root/"mobile-full-proof"/"collection.rs").read_text()
# The genuine verifier remains unchanged except returning success/failure;
# an aborted resource gate must not produce the UI success marker.
collection=collection.replace("consensus:ConsensusRuleSet){","consensus:ConsensusRuleSet)->bool{")
assert collection.count("                return\n")==1
collection=collection.replace("                return\n","                return false\n")
last='println!("TRIDENT_ANDROID_FULL_COLLECTION_PEAK_KIB={}",peak_kib());'
assert collection.count(last)==1
collection=collection.replace(last,last+"\n        true")
s=s[:start]+'''    // Offline only: return a constant status, never serialize witness/proof/tx.
    if full_proof::run(&witness,consensus).await {
        b"TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED".to_vec()
    } else { Vec::new() }'''+s[end:]
# Run the collection on a bounded local two-thread pool, not the process-wide
# Rayon default and not an unsafe process environment mutation.
old='''            tokio::runtime::Builder::new_current_thread().enable_all().thread_stack_size(32*1024*1024)
                .build().expect("runtime").block_on(send_lab::prepare(*coefficients,&blocks,&checkpoint,&recipient,&tip))'''
new='''            rayon::ThreadPoolBuilder::new().num_threads(2).stack_size(32*1024*1024).build().expect("proof pool").install(|| {
                tokio::runtime::Builder::new_current_thread().enable_all().thread_stack_size(32*1024*1024)
                    .build().expect("runtime").block_on(send_lab::prepare(*coefficients,&blocks,&checkpoint,&recipient,&tip))
            })'''
assert s.count(old)==1
s=s.replace(old,new)
# Collection module imports the send_lab witness API via super.
at=s.index("\n}\n}",s.index("    // Offline only:"))
s=s[:at+2]+"\n"+collection+s[at+2:]
p.write_text(s)
change("prepare-jni.py",'"tokio":"1.54.1"}','"tokio":"1.54.1","rayon":"1.12.0"}')
change("prepare-jni.py","'zeroize','tokio')","'zeroize','tokio','rayon')")
# Separate disposable Android app identity, same pinned JNI namespace.
p=mobile/"build.gradle";s=p.read_text().replace("applicationId 'org.lionshare.trident.walletlab'","applicationId 'org.lionshare.trident.walletproof'").replace("testApplicationId 'org.lionshare.trident.walletlab.test'","testApplicationId 'org.lionshare.trident.walletproof.test'")
p.write_text(s)
change("verify-package.py",'gradle) == [pkg], "Application ID differs"','gradle) == ["org.lionshare.trident.walletproof"], "Application ID differs"')
change("build-apk.sh","package: name='org.lionshare.trident.walletlab'","package: name='org.lionshare.trident.walletproof'")
change("AndroidManifest.xml",'TRIDENT Wallet Lab','TRIDENT Genuine Proof Lab')
# Use the existing encrypted vault and exact native receipt checks, replacing
# the public transaction file with a one-shot constant status marker.
p=mobile/"LabVault.java";s=p.read_text()
s=s.replace('ci-public-send.json','ci-genuine-proof-status.txt')
start=s.index("                // A zero balance alone")
end=s.index("                // A send plan",start)
s=s[:start]+'''                if(pending.exists()){
                    require(pending.length()==44);
                    require("TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED".equals(new String(
                        java.nio.file.Files.readAllBytes(pending.toPath()),java.nio.charset.StandardCharsets.US_ASCII)));
                }
'''+s[end:]
# The literal exact size is derived below so typo cannot cause false test.
s=s.replace("pending.length()==44",'pending.length()=="TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED".length()')
s=s.replace("require(tx!=null&&!tx.isEmpty()&&tx.length()<=16*1024*1024);",'require("TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED".equals(tx));')
s=s.replace("// CREATE_NEW prevents preparing a second public transaction; a partial\n                    // record also locks retry. Only the CI harness may transmit this file.","// Persist only a fixed local proof status; no transaction is retained.")
p.write_text(s)
p=mobile/"WalletLab.java";s=p.read_text()
s=s.replace("Prepare 0.09 test NPT","Prove 0.09 test NPT locally").replace("Preparing disposable test transaction locally…","Generating genuine local proofs…")
s=s.replace("Test transaction prepared · awaiting isolated node confirmation","Genuine local proof verified · nothing submitted")
s=s.replace("Pending test transaction · checkpoint unavailable","Local proof previously verified · checkpoint unavailable")
s=s.replace("Test send included at verified checkpoint · no repeat send","Local proof previously verified · no submission")
s=s.replace("No live network access · test only","Offline genuine proof experiment · no submission")
s=s.replace("Test send unavailable · reopen to review","Genuine proof unavailable or resource-bound")
p.write_text(s)
p=mobile/"WalletLabInstrumentation.java";s=p.read_text()
s=s.replace("ci-public-send.json","ci-genuine-proof-status.txt").replace("Prepare 0.09 test NPT","Prove 0.09 test NPT locally").replace("Test transaction prepared · awaiting isolated node confirmation","Genuine local proof verified · nothing submitted")
s=s.replace('for(int i=0;i<120;i++){\n                    runOnMainSync(()->prepared.set','for(int i=0;i<2400;i++){\n                    runOnMainSync(()->prepared.set')
s=s.replace('require(prepared.get()&&pending.isFile()&&pending.length()>0,"native public transaction not prepared");','require(prepared.get()&&pending.isFile()&&"TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED".equals(new String(Files.readAllBytes(pending.toPath()),StandardCharsets.US_ASCII)),"genuine proof not verified");')
s=s.replace('result.putString("send_state","consented_prepared");','result.putString("send_state","consented_prepared");\n                result.putString("genuine_proof","TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED");')
s=s.replace('e.getClass().getSimpleName()+": "+e.getMessage()','e.getClass().getSimpleName()')
p.write_text(s)
# Stop isolated fixture after confirming source funds; never receive a transaction.
p=mobile/"device-send.cjs";s=p.read_text()
start=s.index("  stage='await public Android-generated transaction';")
end=s.index("\n }catch(e)",start)
s=s[:start]+"  console.log('TRIDENT_PROTECTED_PROOF_FIXTURE_READY');"+s[end:]
p.write_text(s)
p=mobile/"check.sh";s=p.read_text()
s=s.replace('emulator -avd trident-native -no-window','emulator -avd trident-native -memory 4096 -no-window')
s=s.replace('package=org.lionshare.trident.walletlab','package=org.lionshare.trident.walletproof')
start=s.index('adb push upstream/target/')
end=s.index('# Exercise the separate test-only APK',start)
s=s[:start]+s[end:]
start=s.index('# Confirm the installed package')
end=s.index('# Use a separate Android instrumentation APK',start)
s=s[:start]+'''installed="$(adb shell pm path --user "$user" "$package" | tr -d '\\r')"
[[ "$installed" == package:* && "$installed" != *$'\\n'* ]]
verified=false
for attempt in 1 2 3; do
  rm -f "$fixture/installed.apk"
  if timeout 60 adb pull "${installed#package:}" "$fixture/installed.apk" && cmp -s mobile-native/out/TRIDENT-Wallet-Lab.apk "$fixture/installed.apk"; then verified=true;break;fi
  sleep 2
done
test "$verified" = true
rm "$fixture/installed.apk"
echo TRIDENT_PROTECTED_PROOF_INSTALLED_BYTES_MATCH
'''+s[end:]
start=s.index('runner="$package.test/')
s=s[:start]+'''runner="$package.test/org.lionshare.trident.walletlab.WalletLabInstrumentation"
adb shell pm list instrumentation | grep -F "$runner"
phase(){
  local name="$1"
  adb shell am force-stop --user "$user" "$package"
  timeout 720 adb shell am instrument --user "$user" -w -r -e storage_phase "$name" "$runner" | tr -d '\\r' | tee "$fixture/instrument-$name.log"
  python3 mobile-native/verify-instrumentation.py "$fixture/instrument-$name.log" "$name"
}
phase create
send_fixture="$(mktemp -d /tmp/trident-device-send-XXXXXXXX)"
adb exec-out run-as "$package" cat no_backup/ci-public-address.txt > "$send_fixture/public-address.txt"
test -s "$send_fixture/public-address.txt"
timeout 600 sudo unshare --net bash -c 'ip link set lo up && exec runuser -u "$1" -- "$2" mobile-native/device-send.cjs "$3"' lab "$(id -un)" "$(command -v node)" "$send_fixture"
test -s "$send_fixture/blocks-2.json" && test -s "$send_fixture/checkpoint-2.json"
echo TRIDENT_PROTECTED_PROOF_NODES_STOPPED
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-blocks.json'" < "$send_fixture/blocks-2.json"
adb shell "run-as $package sh -c 'umask 077; cat > no_backup/ci-receipt-checkpoint.json'" < "$send_fixture/checkpoint-2.json"
phase send_review
grep -Fx 'INSTRUMENTATION_RESULT: genuine_proof=TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED' "$fixture/instrument-send_review.log"
phase send_pending
adb shell "run-as $package test ! -e no_backup/ci-public-send.json"
test ! -e "$send_fixture/transaction.json"
adb shell pm clear --user "$user" "$package" | grep -Fx Success
echo TRIDENT_ANDROID_PROTECTED_GENUINE_COLLECTION_OFFLINE_OK
'''
p.write_text(s)
print("TRIDENT_PROTECTED_GENUINE_COLLECTION_VARIANT_GENERATED")
