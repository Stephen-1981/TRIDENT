#!/usr/bin/env python3
"""Append host-native validation to generated canonical owner session only."""
from pathlib import Path
root=Path(__file__).resolve().parents[2];source=root/"sync-lab"/"owner-host-validation"
def change(path,old,new,count=1):
    p=root/path;s=p.read_text()
    assert s.count(old)==count,(path,old[:90],s.count(old))
    p.write_text(s.replace(old,new))
p="mobile-native/device-send.cjs"
change(p,"'--rpc-modules','Node,Chain,Wallet'","'--rpc-modules','Node,Chain,Wallet,Archival'",2)
anchor="    fs.renameSync(path.join(destination,'checkpoint-'+height+'.tmp'),path.join(destination,'checkpoint-'+height+'.json'));"
change(p,anchor,(source/"worker-validation.cjs").read_text()+anchor)
p="sync-lab/owner-service/relay.cjs"
change(p,"startupMark('CHECKPOINT');",(source/"relay-validation.cjs").read_text()+"startupMark('CHECKPOINT');")
change(p,"const initial=cp(2);startupMark('SIGNER');","const initial=cp(2);requireHostValidation(2,initial,read('blocks-2.json',MAX_BYTES));startupMark('SIGNER');")
change(p,"const bytes=read('blocks-'+h+'.json',MAX_BYTES);","const bytes=read('blocks-'+h+'.json',MAX_BYTES);requireHostValidation(h,c,bytes);")
p="sync-lab/owner-service/session-runner.sh"
change(p,'test -x tools-bin/neptune-core && test -x tools-bin/neptune-cli','test -x tools-bin/neptune-core && test -x tools-bin/neptune-cli && test -x tools-bin/trident_owner_full_block_verify')
change(p,'test -s "$root/checkpoint-2.json"\necho TRIDENT_OWNER_SUPERVISOR_CHECKPOINT_READY','test -s "$root/checkpoint-2.json" && test -s "$root/host-validation-2.json"\necho TRIDENT_OWNER_SUPERVISOR_CHECKPOINT_READY')
change(p,'test -s "$root/checkpoint-3.json"','test -s "$root/checkpoint-3.json" && test -s "$root/host-validation-3.json"')
p="sync-lab/owner-pilot/check.sh"
change(p,'test -s "$fixture/checkpoint-3.json"','test -s "$fixture/checkpoint-3.json"\nfor h in 2 3; do\n    test -s "$fixture/host-validation-$h.json"\n    grep -Fx "TRIDENT_OWNER_HOST_VALIDATED_MOCK_REGTEST_HEIGHT_$h" "$ownerlog"\n    grep -Fx "TRIDENT_OWNER_NATIVE_FULL_NEGATIVES_REJECTED_HEIGHT_$h" "$ownerlog"\n    grep -Fx "TRIDENT_OWNER_NATIVE_FULL_REGTEST_MOCK_OK_HEIGHT_$h" "$ownerlog"\n    for ((i=1;i<=h;i++)); do\n        grep -Fx "TRIDENT_OWNER_FULL_ARCHIVAL_BYTES_AGREE_${h}_HEIGHT_$i" "$ownerlog"\n        grep -Fx "TRIDENT_OWNER_NATIVE_FULL_BLOCK_${h}_HEIGHT_$i" "$ownerlog"\n    done\ndone')
print("TRIDENT_CANONICAL_OWNER_HOST_FULL_VALIDATION_APPENDED")
