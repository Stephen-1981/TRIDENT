#!/usr/bin/env python3
"""Generate isolated integrated receive/send variant from verified baselines.
No baseline changes are committed or APK uploaded."""
from pathlib import Path
import runpy, shutil
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
source=root/"sync-lab"/"integrated"
vault=(mobile/"LabVault.java").read_text()
instrument=(mobile/"WalletLabInstrumentation.java").read_text()
# Reuse distinct app package, native prior anchor and packaging assertions.
runpy.run_path(str(root/"sync-lab"/"device"/"overlay.py"))
for name in ("build.gradle","verify-package.py","build-apk.sh"):
    p=mobile/name
    p.write_text(p.read_text().replace("org.lionshare.trident.walletsync","org.lionshare.trident.walletbeta"))
p=mobile/"AndroidManifest.xml"
p.write_text(p.read_text().replace("TRIDENT Sync Lab","TRIDENT Integrated Lab"))
shutil.copy(source/"SyncStore.java",mobile/"SyncStore.java")
# Prepare a send only from the same fresh signed snapshot that is displayed.
start=vault.index('                // Private, CI-only fixture;')
end=vault.index('                return new Opened',start)
vault=vault[:start]+'''                SyncStore.Snapshot snap=null;
                try{snap=SyncStore.refresh(context,seed,address);if(snap!=null)receipt=snap.receipt;}
                catch(Exception|LinkageError ignored){receipt="";}
                // Confirm the exact pending transaction, not merely a zero balance.
                if(pending.exists()&&"3|0.00000000|0".equals(receipt)){
                    try{
                        if(pending.length()>16*1024*1024||!WalletLab.nativeVerifyTestSendInclusion(
                            snap.raw,snap.checkpoint,java.nio.file.Files.readAllBytes(pending.toPath())))receipt="";
                    }catch(Exception|LinkageError ignored){receipt="";}
                }
                if(snap!=null&&"2|0.10000000|1".equals(receipt)&&!pending.exists()){
                    recipient=snap.recipient;tip=snap.tip;
                }
                if(reviewedRecipient!=null){
                    require(snap!=null&&!recipient.isEmpty()&&recipient.equals(reviewedRecipient)&&tip.equals(reviewedTip)&&!pending.exists());
                    String tx=WalletLab.nativeBuildTestSend(seed,snap.raw,snap.checkpoint,
                        recipient.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        tip.getBytes(java.nio.charset.StandardCharsets.UTF_8),true);
                    require(tx!=null&&!tx.isEmpty()&&tx.length()<=16*1024*1024);
                    java.nio.file.Files.write(pending.toPath(),tx.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        java.nio.file.StandardOpenOption.CREATE_NEW,java.nio.file.StandardOpenOption.WRITE,
                        java.nio.file.StandardOpenOption.SYNC);
                    recipient="";tip="";
                }
'''+vault[end:]
(mobile/"LabVault.java").write_text(vault)
p=mobile/"WalletLab.java"
s=p.read_text().replace("Unavailable · isolated sync variant","Unavailable · authenticated test checkpoint required")
s=s.replace("No send network access · test only","Test only · sends are submitted by isolated test harness")
p.write_text(s)
# Exercise original V6 secure UI, but now with authenticated refresh and prior cursor.
s=instrument
s=s.replace('"create","reopen","receipt","receipt_reopen","receipt_second","receipt_second_reopen","forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged","tamper","missing_key"',
            '"create","send_review","send_pending","send_forged_before","send_spent","send_spent_reopen","send_forged","send_wrongkey","send_restore"')
s=s.replace('Arrays.asList("reopen","receipt","receipt_reopen","receipt_second","receipt_second_reopen","forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged").contains(phaseName)','!"create".equals(phaseName)')
s=s.replace('Arrays.asList("create","reopen","receipt","receipt_reopen","receipt_second","receipt_second_reopen","forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged").contains(phaseName)?"visible":"locked"','"visible"')
s=s.replace("Ready for offline test","Ready for paired test").replace("Unavailable · no node connected","Paired test checkpoints only")
s=s.replace('Arrays.asList("send_spent","send_spent_reopen").contains(phaseName)','Arrays.asList("send_spent","send_spent_reopen","send_restore").contains(phaseName)')
s=s.replace('Arrays.asList("send_pending","send_spent","send_spent_reopen","send_forged").contains(phaseName)','Arrays.asList("send_pending","send_forged_before","send_spent","send_spent_reopen","send_forged","send_wrongkey","send_restore").contains(phaseName)')
s=s.replace('"send_forged".equals(phaseName)?"Pending test transaction · checkpoint unavailable"','Arrays.asList("send_forged","send_forged_before","send_wrongkey").contains(phaseName)?"Pending test transaction · checkpoint unavailable"')
s=s.replace('            byte[] before=record.exists()?Files.readAllBytes(record.toPath()):null;','''            byte[] before=record.exists()?Files.readAllBytes(record.toPath()):null;
            File cursor=new File(getTargetContext().getNoBackupFilesDir(),SyncStore.RECORD);
            byte[] cursorBefore=cursor.exists()?Files.readAllBytes(cursor.toPath()):null;
''')
start=s.index('                    byte[] blocks=Files.readAllBytes(new File(dir,"ci-receipt-blocks.json")')
end=s.index('                    require(WalletLab.nativeVerifyTestSendInclusion',start)
s=s[:start]+'''                    org.json.JSONObject stored=new org.json.JSONObject(new String(Files.readAllBytes(cursor.toPath()),StandardCharsets.UTF_8));
                    org.json.JSONObject pair=new org.json.JSONObject(new String(Files.readAllBytes(new File(dir,SyncStore.PAIR).toPath()),StandardCharsets.UTF_8));
                    byte[] blocks=java.util.Base64.getDecoder().decode(stored.getString("payload"));
                    byte[] cp=new org.json.JSONObject().put("network","regtest").put("address",actualAddress.get())
                        .put("first",pair.getString("first")).put("recipient",pair.getString("recipient"))
                        .put("height",stored.getInt("height")).put("tip",stored.getString("tip")).toString().getBytes(StandardCharsets.UTF_8);
'''+s[end:]
at=s.index('            result.putString("receive_state"')
s=s[:at]+'''            boolean rejected=Arrays.asList("send_forged_before","send_forged","send_wrongkey").contains(phaseName);
            if(rejected)require(cursorBefore!=null&&Arrays.equals(cursorBefore,Files.readAllBytes(cursor.toPath())),"rejected sync changed stored cursor");
            if(firstPaid||spent){
                org.json.JSONObject stored=new org.json.JSONObject(new String(Files.readAllBytes(cursor.toPath()),StandardCharsets.UTF_8));
                require(stored.getInt("height")== (firstPaid?2:3),"stored height mismatch");
                require(stored.getString("receipt").equals(firstPaid?"2|0.10000000|1":"3|0.00000000|0"),"stored receipt mismatch");
            }
            result.putString("sync_result","TRIDENT_ANDROID_INTEGRATED_SYNC_SEND_PHASE_OK");
'''+s[at:]
(mobile/"WalletLabInstrumentation.java").write_text(s)
# The actual V6 send fixture gains a second read-only node RPC and compares
# exact unmodified bytes before any signed checkpoint gets relayed to Android.
p=mobile/"device-send.cjs"
s=p.read_text()
pairs=[
    ("'--rpc-port','9899','--peer-port'","'--listen-rpc','127.0.0.1:9897','--rpc-modules','Node,Chain,Wallet','--rpc-port','9899','--peer-port'"),
    ("  async function exportCheckpoint(tip,height){\n    stage='export canonical wallet blocks at '+height;","  async function exportCheckpoint(tip,height){\n    stage='export canonical wallet blocks at '+height;\n    async function readRaw(port){"),
    ("fetch('http://127.0.0.1:9797/',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(request)","fetch('http://127.0.0.1:'+port+'/',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(request)"),
    ("    // Preserve original JSON, especially 64-bit integers.\n    fs.writeFileSync","    return raw;\n    }\n    const raw=await readRaw(9797),peer=await readRaw(9897);check(raw.equals(peer));\n    console.log('TRIDENT_INTEGRATED_SYNC_INDEPENDENT_NODE_BYTES_HEIGHT_'+height);\n    // Preserve original JSON, especially 64-bit integers.\n    fs.writeFileSync"),
    ("fs.writeFileSync(path.join(destination,'checkpoint-'+height+'.json'),JSON.stringify({","fs.writeFileSync(path.join(destination,'checkpoint-'+height+'.tmp'),JSON.stringify({"),
    ("    }),{mode:0o600,flag:'wx'});\n  }","    }),{mode:0o600,flag:'wx'});\n    fs.renameSync(path.join(destination,'checkpoint-'+height+'.tmp'),path.join(destination,'checkpoint-'+height+'.json'));\n  }")
]
for old,new in pairs:
    if s.count(old)!=1: raise RuntimeError("unexpected device-send baseline")
    s=s.replace(old,new)
p.write_text(s)
print("TRIDENT_DISPOSABLE_INTEGRATED_VARIANT_GENERATED")
