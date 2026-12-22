#!/usr/bin/env python3
"""Generate separate test-only app-to-relay submit experiment."""
from pathlib import Path
import runpy,shutil
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
source=root/"sync-lab"/"submission"
runpy.run_path(str(root/"sync-lab"/"integrated"/"overlay.py"))
for name in ("build.gradle","verify-package.py","build-apk.sh"):
    p=mobile/name;p.write_text(p.read_text().replace("org.lionshare.trident.walletbeta","org.lionshare.trident.walletgateway"))
p=mobile/"AndroidManifest.xml";p.write_text(p.read_text().replace("TRIDENT Integrated Lab","TRIDENT Submit Lab"))
shutil.copy(source/"SyncStore.java",mobile/"SyncStore.java")
def change(name,pairs):
    p=mobile/name;s=p.read_text()
    for old,new in pairs:
        if s.count(old)!=1:raise RuntimeError(f"unexpected baseline {name}: {old[:80]}")
        s=s.replace(old,new)
    p.write_text(s)
change("LabVault.java",[
    ("String reviewedRecipient, String reviewedTip) throws Exception {","String reviewedRecipient, String reviewedTip, boolean submit) throws Exception {"),
    ("                if(reviewedRecipient!=null){","                if(pending.exists()&&snap!=null){\n                    try{if(SyncStore.validPendingPlan(context,snap,pending)){recipient=snap.recipient;tip=snap.tip;}}catch(Exception ignored){}\n                }\n                if(submit){\n                    require(reviewedRecipient==null&&snap!=null);\n                    SyncStore.submit(context,snap,pending);\n                }\n                if(reviewedRecipient!=null){"),
    ("                    recipient=\"\";tip=\"\";","                    SyncStore.rememberPlan(context,snap,tx.getBytes(java.nio.charset.StandardCharsets.UTF_8));\n                    recipient=\"\";tip=\"\";"),
    ("new Opened(created,address,receipt,recipient,tip,pending.exists())","new Opened(created,address,receipt,recipient,tip,pending.exists(),new File(context.getNoBackupFilesDir(),SyncStore.ATTEMPT).exists())"),
    ("final boolean created,pending;","final boolean created,pending,attempted;"),
    ("String tip,boolean pending){this.created=created;this.address=address;this.receipt=receipt;this.recipient=recipient;this.tip=tip;this.pending=pending;}","String tip,boolean pending,boolean attempted){this.created=created;this.address=address;this.receipt=receipt;this.recipient=recipient;this.tip=tip;this.pending=pending;this.attempted=attempted;}"),
    ("readFully(),recipient,tip);","readFully(),recipient,tip,false);")
])

p=mobile/"LabVault.java";s=p.read_text()
assert s.count("file.readFully(),null,null);")==2
s=s.replace("file.readFully(),null,null);","file.readFully(),null,null,false);")
s=s.rstrip()[:-1]+'''
    static synchronized void submitTestSend(Context context)throws Exception {
        File base=new File(context.getNoBackupFilesDir(),FILE);
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        require(base.isFile()&&base.length()==RECORD&&ks.containsAlias(ALIAS));
        Opened opened=validate(context,false,lookup(ks),new AtomicFile(base).readFully(),null,null,true);
        require(opened.pending&&opened.attempted);
    }
}
'''
p.write_text(s)
change("WalletLab.java",[
    ("private Button run,sendButton;","private Button run,sendButton,submitButton;"),
    ("locked.addView(sendButton);","locked.addView(sendButton);\n        submitButton=new Button(this);submitButton.setAllCaps(false);submitButton.setText(\"Submit prepared test send\");submitButton.setEnabled(false);locked.addView(submitButton);submitButton.setOnClickListener(v->submitSend());"),
    ("disclosure.setEnabled(false);sendButton.setEnabled(false);","disclosure.setEnabled(false);sendButton.setEnabled(false);submitButton.setEnabled(false);"),
    ("boolean pending=false;","boolean pending=false,attempted=false;"),
    ("pending=opened.pending;","pending=opened.pending;attempted=opened.attempted;"),
    ("final boolean hasPending=pending;","final boolean hasPending=pending,wasAttempted=attempted;"),
    ('sendStatus.setText(verifiedReceipt.isEmpty()?"Pending test transaction · checkpoint unavailable":verifiedReceipt.startsWith("3|0.00000000|0")?"Test send included at verified checkpoint · no repeat send":"Test transaction prepared · awaiting isolated node confirmation");',
     'sendStatus.setText(verifiedReceipt.isEmpty()?"Pending test transaction · checkpoint unavailable":verifiedReceipt.startsWith("3|0.00000000|0")?"Test send included at verified checkpoint · no repeat send":wasAttempted?"Submission attempted · awaiting isolated node confirmation":"Test transaction prepared · awaiting isolated node confirmation");\n                        if(!planRecipient.isEmpty())sendPlan.setText("Recipient: "+planRecipient+"\\nAmount: 0.09000000 test NPT\\nFee: 0.01000000 test NPT");\n                        submitButton.setEnabled(!wasAttempted&&!planRecipient.isEmpty()&&verifiedReceipt.startsWith("2|0.10000000|1"));'),
    ('sendStatus.setText(ok?"Test transaction prepared · awaiting isolated node confirmation":"Test send unavailable · reopen to review");',
     'sendStatus.setText(ok?"Test transaction prepared · awaiting isolated node confirmation":"Test send unavailable · reopen to review");\n                submitButton.setEnabled(ok);')
])
p=mobile/"WalletLab.java";s=p.read_text().replace("Test only · sends are submitted by isolated test harness","Test only · paired isolated submission relay")
s=s.rstrip()[:-1]+'''
    private void submitSend(){
        if(!submitButton.isEnabled()||!run.isEnabled())return;
        submitButton.setEnabled(false);run.setEnabled(false);sendStatus.setText("Submitting reviewed test transaction…");
        new Thread(()->{
            boolean queued=false;
            try{LabVault.submitTestSend(this);queued=true;}catch(Exception|LinkageError ignored){}
            final boolean accepted=queued;
            final boolean attempted=new java.io.File(getNoBackupFilesDir(),SyncStore.ATTEMPT).exists();
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                sendStatus.setText(accepted?"Test transaction queued · awaiting isolated node confirmation":
                    attempted?"Submission attempted · awaiting isolated node confirmation":"Submission unavailable · reopen to review");
                run.setEnabled(true);
            });
        },"trident-submit-test").start();
    }
}
'''
p.write_text(s)
p=mobile/"WalletLabInstrumentation.java";s=p.read_text()
s=s.replace('"create","send_review","send_pending","send_forged_before"','"create","send_review","send_submit","send_pending","send_forged_before"')
s=s.replace('"receipt_reopen","send_review","send_pending"','"receipt_reopen","send_review","send_submit","send_pending"')
# Keep original consent test; require no submission attempt before separate tap.
needle='                result.putString("send_state","consented_prepared");'
assert s.count(needle)==1
s=s.replace(needle,'''                require(!new File(getTargetContext().getNoBackupFilesDir(),SyncStore.ATTEMPT).exists(),"prepared without submission consent");
                result.putString("send_state","consented_prepared");
            } else if("send_submit".equals(phaseName)){
                File attempt=new File(getTargetContext().getNoBackupFilesDir(),SyncStore.ATTEMPT);
                require(pending.isFile()&&!attempt.exists(),"pending or initial attempt invalid");
                byte[] original=Files.readAllBytes(pending.toPath());
                runOnMainSync(()->{
                    View submit=findText(lab.getWindow().getDecorView(),"Submit prepared test send",false);
                    View plan=findText(lab.getWindow().getDecorView(),"Recipient: nolgar1",true);require(plan instanceof TextView&&((TextView)plan).getText().toString().contains("Fee: 0.01000000 test NPT"),"prepared recipient and fee missing");\n                    require(submit instanceof Button&&submit.isEnabled()&&submit.performClick(),"explicit submit unavailable");
                });
                AtomicReference<Boolean> queued=new AtomicReference<>(false);
                for(int i=0;i<120;i++){
                    runOnMainSync(()->queued.set(findText(lab.getWindow().getDecorView(),"Test transaction queued · awaiting isolated node confirmation",false)!=null));
                    if(queued.get())break;SystemClock.sleep(250);
                }
                require(queued.get()&&attempt.isFile()&&attempt.length()==64,"relay submission not queued");
                require(Arrays.equals(original,Files.readAllBytes(pending.toPath())),"pending changed on submit");
                runOnMainSync(()->{
                    View submit=findText(lab.getWindow().getDecorView(),"Submit prepared test send",false);
                    require(submit instanceof Button&&!submit.isEnabled(),"repeat submit enabled");submit.performClick();
                });
                result.putString("send_state","submitted_once");''')
s=s.replace('"Test transaction prepared · awaiting isolated node confirmation",false)!=null,"pending status mismatch"','"Submission attempted · awaiting isolated node confirmation",false)!=null,"pending status mismatch"')
needle='                    require(button instanceof Button&&!button.isEnabled(),"repeat send enabled");'
assert s.count(needle)==1
s=s.replace(needle,needle+'''
                    View submit=findText(root,"Submit prepared test send",false);
                    require(submit instanceof Button&&!submit.isEnabled(),"repeat submission enabled");submit.performClick();
''')
s=s.replace('                byte[] original=Files.readAllBytes(pending.toPath());\n                if(spent){','                require(new File(getTargetContext().getNoBackupFilesDir(),SyncStore.ATTEMPT).length()==64,"submission attempt lost");\n                byte[] original=Files.readAllBytes(pending.toPath());\n                if(spent){')
s=s.replace("TRIDENT_ANDROID_INTEGRATED_SYNC_SEND_PHASE_OK","TRIDENT_ANDROID_EXPLICIT_SUBMIT_PHASE_OK")
p.write_text(s)
print("TRIDENT_DISPOSABLE_GATEWAY_SUBMISSION_VARIANT_GENERATED")
