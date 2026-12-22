#!/usr/bin/env python3
"""Generate a separate, CI-only Android networking variant in the disposable
checkout. Never commit the transformed files or upload its APK."""
from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
source=root/"sync-lab"/"device"
def change(name, pairs):
    p=mobile/name
    text=p.read_text()
    for old,new in pairs:
        if text.count(old)!=1: raise RuntimeError(f"Unexpected baseline in {name}: {old[:60]}")
        text=text.replace(old,new)
    p.write_text(text)
shutil.copy(root/"sync-lab"/"android"/"PairedCheckpoint.java",mobile)
shutil.copy(source/"SyncStore.java",mobile)
change("AndroidManifest.xml",[
    ('    <application','    <uses-permission android:name="android.permission.INTERNET"/>\n    <application'),
    ('TRIDENT Wallet Lab','TRIDENT Sync Lab'),
    ('android:usesCleartextTraffic="false"','android:usesCleartextTraffic="true"')
])
change("build.gradle",[
    ("applicationId 'org.lionshare.trident.walletlab'","applicationId 'org.lionshare.trident.walletsync'"),
    ("testApplicationId 'org.lionshare.trident.walletlab.test'","testApplicationId 'org.lionshare.trident.walletsync.test'"),
    ("versionCode 5","versionCode 7"),
    ("versionName '0.4-native-lab.5'","versionName '0.4-sync-lab.7'")
])
change("verify-package.py",[
    ('gradle) == [pkg], "Application ID differs"','gradle) == ["org.lionshare.trident.walletsync"], "Application ID differs"')
])
change("build-apk.sh",[
    ('cp mobile-native/WalletLab.java mobile-native/LabVault.java','cp mobile-native/WalletLab.java mobile-native/LabVault.java mobile-native/PairedCheckpoint.java mobile-native/SyncStore.java'),
    ("package: name='org.lionshare.trident.walletlab'","package: name='org.lionshare.trident.walletsync'"),
    ('if grep \'^uses-permission\' "$dir/manifest.txt"; then exit 1; fi','test "$(grep \'^uses-permission\' "$dir/manifest.txt")" = "uses-permission: name=\'android.permission.INTERNET\'"')
])
change("jni.rs",[
    ('struct ReceiptCheckpoint { network:String, address:String, first:String, tip:String, height:u64 }',
     'struct ReceiptCheckpoint { network:String, address:String, first:String, tip:String, height:u64, previous_height:Option<u64>, previous_tip:Option<String> }'),
    ('    for (i,block) in blocks.iter().enumerate(){\n        if block.kernel.header.height.value()!=(i as u64+1)||',
     '    match (&cp.previous_height,&cp.previous_tip) {\n        (None,None)=>{},\n        (Some(h),Some(t)) if *h>=2&&*h<=cp.height => { if format!("{:x}",blocks.get((*h-1) as usize)?.hash())!=*t{return None} },\n        _=>return None\n    }\n    for (i,block) in blocks.iter().enumerate(){\n        if block.kernel.header.height.value()!=(i as u64+1)||')
])
# No offline fallback, no send plan in the networking experiment.
p=mobile/"LabVault.java"
s=p.read_text()
start=s.index('                if(blocks.isFile()&&checkpoint.isFile()')
end=s.index('                // A zero balance alone',start)
s=s[:start]+'''                try{ receipt=SyncStore.refresh(context,seed,address); }
                catch(Exception | LinkageError ignored){receipt="";}
'''+s[end:]
# Remove send preparation entirely in this variant; do not allow fixture imports.
start=s.index('                // A zero balance alone')
end=s.index('                return new Opened',start)
s=s[:start]+'''                require(reviewedRecipient==null && !pending.exists());
'''+s[end:]
p.write_text(s)
change("WalletLab.java",[
    ('REGTEST  •  OFFLINE  •  TEST BUILD','REGTEST  •  PAIRED LOOPBACK  •  TEST BUILD'),
    ('Unavailable · no node connected','Paired test checkpoints only'),
    ('Unspent at trusted test block · not a live balance','Unspent at paired test block · not mainnet'),
    ('sendPlan=label("Unavailable · requires an isolated CI send fixture"','sendPlan=label("Unavailable · isolated sync variant"'),
    ('sendPlan.setText("Unavailable · requires an isolated CI send fixture")','sendPlan.setText("Unavailable · isolated sync variant")')
])
# Reuse the proven secure Activity test harness for the new phases.
p=mobile/"WalletLab.java"
s=p.read_text().replace("Ready for offline test","Ready for paired test").replace("No live network access · test only","No send network access · test only")
p.write_text(s)
p=mobile/"WalletLabInstrumentation.java"
s=p.read_text()
old='"create","reopen","receipt","receipt_reopen","receipt_second","receipt_second_reopen","forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged","tamper","missing_key"'
new='"create","first","repeat","native-forged","second","wrong-key","rollback","restore"'
assert s.count(old)==1
s=s.replace(old,new)
s=s.replace('Arrays.asList("reopen","receipt","receipt_reopen","receipt_second","receipt_second_reopen","forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged").contains(phaseName)','!"create".equals(phaseName)')
s=s.replace('Arrays.asList("create","reopen","receipt","receipt_reopen","receipt_second","receipt_second_reopen","forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged").contains(phaseName)?"visible":"locked"','"visible"')
s=s.replace('Unavailable · no node connected','Paired test checkpoints only').replace("Ready for offline test","Ready for paired test")
s=s.replace('Arrays.asList("receipt","receipt_reopen","send_review","send_pending").contains(phaseName)','Arrays.asList("first","repeat").contains(phaseName)')
s=s.replace('Arrays.asList("receipt_second","receipt_second_reopen").contains(phaseName)','Arrays.asList("second","restore").contains(phaseName)')
s=s.replace('Arrays.asList("send_spent","send_spent_reopen").contains(phaseName)','false')
s=s.replace('            byte[] before=record.exists()?Files.readAllBytes(record.toPath()):null;','''            byte[] before=record.exists()?Files.readAllBytes(record.toPath()):null;
            File cursor=new File(getTargetContext().getNoBackupFilesDir(),SyncStore.RECORD);
            byte[] cursorBefore=cursor.exists()?Files.readAllBytes(cursor.toPath()):null;''')
start=s.index('            File pending =')
end=s.index('            result.putString("receive_state"',start)
s=s[:start]+'''            File pending=new File(getTargetContext().getNoBackupFilesDir(),"ci-public-send.json");
            require(!pending.exists(),"sync variant prepared a send");
            boolean rejected=Arrays.asList("native-forged","wrong-key","rollback").contains(phaseName);
            if(rejected)require(cursorBefore!=null&&Arrays.equals(cursorBefore,Files.readAllBytes(cursor.toPath())),"rejected response changed persisted cursor");
            if(firstPaid||secondPaid){
                org.json.JSONObject stored=new org.json.JSONObject(new String(Files.readAllBytes(cursor.toPath()),StandardCharsets.UTF_8));
                require(stored.getInt("height")== (firstPaid?2:3),"durable cursor height mismatch");
                require(stored.getString("receipt").equals(firstPaid?"2|0.10000000|1":"3|0.30000000|2"),"persisted balance mismatch");
            }
            result.putString("sync_phase",phaseName);
            result.putString("sync_result","TRIDENT_ANDROID_AUTHENTICATED_SYNC_PHASE_OK");
'''+s[end:]
p.write_text(s)
change("device-receipt.cjs",[
    ("await fundDisposableRegtest((...args)=>cli(\'a\',...args),{report:", "await fundDisposableRegtest((...args)=>cli(\'a\',...args),{attempts:270,report:"),
    ("'--rpc-port','9899','--peer-port'","'--listen-rpc','127.0.0.1:9897','--rpc-modules','Node,Chain,Wallet','--rpc-port','9899','--peer-port'"),
    ("  async function exportCheckpoint(tip,height){\n    stage='export canonical wallet blocks at '+height;","  async function exportCheckpoint(tip,height){\n    stage='export canonical wallet blocks at '+height;\n    async function readRaw(port){"),
    ("fetch('http://127.0.0.1:9797/'","fetch('http://127.0.0.1:'+port+'/'"),
    ("    // Preserve original JSON, especially 64-bit integers.\n    fs.writeFileSync","    return raw;\n    }\n    const raw=await readRaw(9797),peer=await readRaw(9897);check(raw.equals(peer));\n    console.log('TRIDENT_DEVICE_SYNC_INDEPENDENT_NODE_BYTES_HEIGHT_'+height);\n    // Preserve original JSON, especially 64-bit integers.\n    fs.writeFileSync"),
    ("fs.writeFileSync(path.join(destination,'checkpoint-'+height+'.json'),JSON.stringify({", "fs.writeFileSync(path.join(destination,'checkpoint-'+height+'.tmp'),JSON.stringify({"),
    ("    }),{mode:0o600,flag:'wx'});\n  }", "    }),{mode:0o600,flag:'wx'});\n    fs.renameSync(path.join(destination,'checkpoint-'+height+'.tmp'),path.join(destination,'checkpoint-'+height+'.json'));\n  }"),
    ("  const tip3=await pay('0.20000000',tip2,3);","  stage='await device first checkpoint acceptance';\n  await until(()=>fs.existsSync(path.join(destination,'first-accepted')));\n  const tip3=await pay('0.20000000',tip2,3);")
])
print("TRIDENT_DISPOSABLE_SYNC_VARIANT_GENERATED")
