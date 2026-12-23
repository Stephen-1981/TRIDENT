#!/usr/bin/env python3
"""Isolated Android private pairing experiment; never publish this APK."""
from pathlib import Path
import runpy, shutil
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
source=root/"sync-lab"/"enrollment-device"
runpy.run_path(str(root/"sync-lab"/"tls-pair"/"overlay.py"))
def change(name,pairs):
    p=mobile/name;s=p.read_text()
    for old,new in pairs:
        if s.count(old)!=1:raise RuntimeError(f"unexpected baseline {name}: {old[:75]}")
        s=s.replace(old,new)
    p.write_text(s)
for name in ("build.gradle","verify-package.py","build-apk.sh"):
    p=mobile/name;p.write_text(p.read_text().replace("org.lionshare.trident.wallettls","org.lionshare.trident.walletenroll"))
change("AndroidManifest.xml",[("TRIDENT Pinned Test Wallet","TRIDENT Private Pairing Lab")])
change("verify-package.py",[('"nativeBuildTestSend","nativeVerifyTestSendInclusion")','"nativeBuildTestSend","nativeVerifyTestSendInclusion","nativeValidateTestRecipient")')])
for name in ("EnrollmentStore.java","EnrollmentPanel.java","SyncStore.java"):
    shutil.copy(source/name,mobile/name)
shutil.copy(root/"sync-lab"/"enrollment"/"PairingEnvelope.java",mobile/"PairingEnvelope.java")
change("build-apk.sh",[
    ("mobile-native/PairedCheckpoint.java mobile-native/SyncStore.java",
     "mobile-native/PairedCheckpoint.java mobile-native/SyncStore.java mobile-native/EnrollmentStore.java mobile-native/EnrollmentPanel.java mobile-native/PairingEnvelope.java"),
    ('    cp "$native" "$dir/lib/$abi/"','    grep -F "Java_org_lionshare_trident_walletlab_WalletLab_nativeValidateTestRecipient" "$dir/symbols-$abi.txt"\n    cp "$native" "$dir/lib/$abi/"')
])
change("WalletLab.java",[
    ("    private boolean loaded;","    private boolean loaded;\n    EnrollmentPanel enrollment;\n    static native boolean nativeValidateTestRecipient(byte[] recipient);"),
    ("REGTEST  •  PINNED ENCRYPTED LOOPBACK  •  TEST BUILD","REGTEST  •  PRIVATE ENCRYPTED PAIRING  •  TEST BUILD"),
    ("column.addView(run,runParams);","column.addView(run,runParams);\n        enrollment=new EnrollmentPanel(this,card(column),run);"),
    ('run.setOnClickListener(v->openWallet());','run.setOnClickListener(v->openWallet());\n        if(loaded)enrollment.ready();')
])
p=mobile/"WalletLab.java";s=p.read_text();s=s.rstrip()[:-1]+'''
    @Override protected void onActivityResult(int request,int result,android.content.Intent data){
        super.onActivityResult(request,result,data);
        if(request==EnrollmentPanel.PICK&&enrollment!=null)enrollment.result(result,data);
    }
    @Override protected void onResume(){super.onResume();if(enrollment!=null)enrollment.resumed();}
    @Override protected void onPause(){if(enrollment!=null)enrollment.paused();super.onPause();}
    @Override protected void onDestroy(){if(enrollment!=null)enrollment.destroyed();super.onDestroy();}
}
''';p.write_text(s)
p=mobile/"jni.rs";p.write_text(p.read_text()+"\n"+(source/"recipient.rs").read_text())
shutil.copy(source/"WalletLabInstrumentation.java",mobile/"WalletLabInstrumentation.java")
# A timed-out single mining mutation is ambiguous; only extend bounded observation.
change("device-send.cjs", [("  let confirmedTip;\n  await until(()=>{net();const tip=cli('a','tip-digest');\n    if(!digest.test(tip)||tip===tip2||cli('b','tip-digest')!==tip||\n      cli('a','block-height')!=='Block height: 3'||cli('b','block-height')!=='Block height: 3'||\n      cli('b','confirmed-available-balance')!=='0.09000000'||cli('b','unconfirmed-available-balance')!=='0.09000000')return false;\n    const x=new Set(list(cli('a','block-outputs',tip))),y=new Set(list(cli('b','block-outputs',tip)));\n    if(!expectedOutputs.every(v=>x.has(v)&&y.has(v)))return false;\n    confirmedTip=tip;return true});\n", "  let confirmedTip,observation='unavailable';\n  // One mining mutation only. A tarpc deadline is ambiguous; extend ONLY\n  // read-only confirmation observation, with a wall-clock bound.\n  const confirmationDeadline=performance.now()+270000;\n  const observeCli=(...args)=>{if(performance.now()>=confirmationDeadline)throw Error('deadline');return cli(...args)};\n  while(performance.now()<confirmationDeadline){\n   try{\n    const ready=(()=>{check(observeCli('a','network')==='regtest'&&observeCli('b','network')==='regtest');const tip=observeCli('a','tip-digest');\n    observation='prior-tip-or-peer-not-converged';\n    if(!digest.test(tip)||tip===tip2||observeCli('b','tip-digest')!==tip)return false;\n    observation='unexpected-confirmation-height';\n    if(observeCli('a','block-height')!=='Block height: 3'||observeCli('b','block-height')!=='Block height: 3')return false;\n    observation='exact-recipient-balance-not-observed';\n    if(observeCli('b','confirmed-available-balance')!=='0.09000000'||observeCli('b','unconfirmed-available-balance')!=='0.09000000')return false;\n    observation='exact-sent-outputs-not-observed';\n    const x=new Set(list(observeCli('a','block-outputs',tip))),y=new Set(list(observeCli('b','block-outputs',tip)));\n    if(!expectedOutputs.every(v=>x.has(v)&&y.has(v)))return false;\n    confirmedTip=tip;return true})();\n    if(ready)break;\n   }catch{observation='confirmation-read-unavailable'}\n   await sleep(1000)\n  }\n  if(!confirmedTip){\n   console.log('Device confirmation observation:',observation);\n   for(const [name,child] of [['a',a],['b',b]]){\n    console.log('Device confirmation node '+name+':',child.exitCode===null&&child.signalCode===null?'running':'stopped');\n    const logFd=fs.openSync(path.join(dir,name+'.log'),'r');\n    try{\n     const size=fs.fstatSync(logFd).size,buf=Buffer.alloc(Math.min(size,256*1024));\n     fs.readSync(logFd,buf,0,buf.length,Math.max(0,size-buf.length));\n     const log=buf.toString('utf8');\n     for(const [label,pattern] of [\n      ['mock-block-height-three',/Mined RegTest block of height 3(?:\\D|$)/i],\n      ['stack-overflow',/stack overflow|overflowed its stack/i],\n      ['panic',/panicked at/i],['out-of-memory',/out of memory|memory allocation.*failed/i],\n      ['block-rejected',/block.*(?:invalid|reject)|invalid.*block/i],['rpc-deadline',/deadline|timed out/i],\n      ['shutdown',/shutting down|shutdown requested/i]\n     ])if(pattern.test(log))console.log('Device confirmation node '+name+' log category:',label);\n     buf.fill(0)\n    }finally{fs.closeSync(logFd)}\n   }\n   throw Error('confirmation observation deadline');\n  }\n")])
print("TRIDENT_DISPOSABLE_PRIVATE_ENROLLMENT_VARIANT_GENERATED")
