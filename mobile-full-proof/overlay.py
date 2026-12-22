#!/usr/bin/env python3
"""Prepare the disposable full-proof experiment; preserve existing send gate."""
from pathlib import Path
root=Path(__file__).resolve().parent.parent
mobile=root/"mobile-send"
p=mobile/"send.rs"
s=p.read_text()
start=s.index("    // A genuine STARK for this transaction's generation-address lock claim.")
end=s.index("\n}\nfn main(){",start)
s=s[:start]+"    full_proof::run(&witness,consensus).await;"+s[end:]
s+="\n"+(root/"mobile-full-proof"/"collection.rs").read_text()
p.write_text(s)
p=mobile/"fixture.cjs"
s=p.read_text()
start=s.index("  stage='await public Android-generated transaction';")
end=s.index("\n }catch(e)",start)
s=s[:start]+"  console.log('TRIDENT_FULL_PROOF_ISOLATED_FIXTURE_READY');"+s[end:]
s=s.replace("{report:message=>console.log('Funding:',message)}","{attempts:270,report:message=>console.log('Funding:',message)}")
p.write_text(s)
p=mobile/"check.sh"
s=p.read_text()
s=s.replace('emulator -avd trident-send -no-window','emulator -avd trident-send -memory 4096 -no-window')
# Stop both nodes before any proving, and never pull a transaction, proof or seed.
# This fixture deliberately exits after writing the confirmed input. Run it
# synchronously and require its successful exit instead of polling a live PID.
start=s.index("timeout 780 sudo unshare")
end=s.index('test -f "$fixture/ready"',start)
line=s[start:s.index("\n",start)]
assert line.endswith(" &")
s=s[:start]+line[:-2].replace("timeout 780","timeout 600")+"\n"+s[end:]
start=s.index('result="$(timeout 180 adb shell')
s=s[:start]+'''echo TRIDENT_FULL_PROOF_NODES_STOPPED_BEFORE_PROVING
timeout 600 adb shell 'RAYON_NUM_THREADS=2 /data/local/tmp/trident-send/send prepare /data/local/tmp/trident-send' | tr -d '\\r' | tee /tmp/trident-full-proof-result.log
log=/tmp/trident-full-proof-result.log
grep -Fx TRIDENT_ANDROID_NATIVE_TRANSACTION_VM_VALIDATED "$log"
required="$(sed -n 's/^TRIDENT_FULL_PROOF_REQUIRED_COMPONENTS=//p' "$log")"
[[ "$required" =~ ^[6-8]$ ]]
if grep -Fx TRIDENT_ANDROID_GENUINE_FULL_COLLECTION_VERIFIED "$log"; then
  test "$(grep -c '^TRIDENT_FULL_PROOF_COMPONENT_VERIFIED=' "$log")" = "$required"
  grep -Ex 'TRIDENT_ANDROID_FULL_COLLECTION_ELAPSED_MS=[0-9]+' "$log"
  grep -Ex 'TRIDENT_ANDROID_FULL_COLLECTION_PEAK_KIB=[0-9]+' "$log"
  ! grep -q TRIDENT_ANDROID_FULL_PROOF_RESOURCE_BOUND "$log"
else
  grep -Fx TRIDENT_ANDROID_FULL_PROOF_RESOURCE_BOUND "$log"
  grep -Ex 'TRIDENT_FULL_PROOF_(TRACE|MEMORY)_CAP_REACHED=[a-z_]+:[0-9]+' "$log"
fi
# No public transaction (nor any proof or private witness) is exported.
adb shell 'test ! -e /data/local/tmp/trident-send/transaction.json'
echo TRIDENT_ANDROID_FULL_PROOF_EXPERIMENT_FINISHED
'''
p.write_text(s)
print("TRIDENT_FULL_PROOF_DISPOSABLE_VARIANT_GENERATED")
