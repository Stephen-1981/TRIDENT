#!/usr/bin/env python3
"""Integrated disposable private test wallet, preserves proven mocks and recovery."""
from pathlib import Path
import runpy,shutil
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native";source=root/"sync-lab"/"wallet-beta"
runpy.run_path(str(root/"sync-lab"/"enrollment-device"/"overlay.py"))
def change(name,pairs):
    p=mobile/name;s=p.read_text()
    for old,new in pairs:
        if s.count(old)!=1:raise RuntimeError(f"unexpected {name}: {old[:80]}")
        s=s.replace(old,new)
    p.write_text(s)
for name in ("build.gradle","verify-package.py","build-apk.sh"):
    p=mobile/name;p.write_text(p.read_text().replace("org.lionshare.trident.walletenroll","org.lionshare.trident.walletbeta"))
change("AndroidManifest.xml",[("TRIDENT Private Pairing Lab","TRIDENT Private Test Wallet")])
change("verify-package.py",[('"nativeVerifyTestSendInclusion","nativeValidateTestRecipient")','"nativeVerifyTestSendInclusion","nativeValidateTestRecipient","nativeBackupPhrase","nativeVerifyBackupPhrase")')])
change("build-apk.sh",[
    ("mobile-native/EnrollmentPanel.java mobile-native/PairingEnvelope.java","mobile-native/EnrollmentPanel.java mobile-native/PairingEnvelope.java mobile-native/RecoveryPanel.java"),
    ('    cp "$native" "$dir/lib/$abi/"','    grep -F "Java_org_lionshare_trident_walletlab_WalletLab_nativeBackupPhrase" "$dir/symbols-$abi.txt"\n    grep -F "Java_org_lionshare_trident_walletlab_WalletLab_nativeVerifyBackupPhrase" "$dir/symbols-$abi.txt"\n    cp "$native" "$dir/lib/$abi/"')])
# Append exact previously reviewed protected-vault recovery methods. Existing
# check/prepare/submit and encryption/alias remain intact, no second vault.
p=mobile/"LabVault.java";s=p.read_text();assert s.rstrip().endswith("}")
p.write_text(s.rstrip()[:-1]+"\n"+(root/"mobile-backup"/"vault-extra.java").read_text()+"\n}\n")
p=mobile/"jni.rs";p.write_text(p.read_text()+"\n"+(root/"mobile-backup"/"backup.rs").read_text())
shutil.copy(source/"RecoveryPanel.java",mobile/"RecoveryPanel.java")
change("WalletLab.java",[
    ("    EnrollmentPanel enrollment;","    EnrollmentPanel enrollment;\n    private RecoveryPanel recovery;\n    private Button copyAddress;\n    static native String nativeBackupPhrase(byte[] entropy);\n    static native boolean nativeVerifyBackupPhrase(byte[] seed,byte[] entered);"),
    ('receiveAddress.setVisibility(View.GONE);receive.addView(receiveAddress);','''receiveAddress.setVisibility(View.GONE);receive.addView(receiveAddress);
        copyAddress=new Button(this);copyAddress.setText("Copy test address");copyAddress.setAllCaps(false);copyAddress.setEnabled(false);receive.addView(copyAddress);
        copyAddress.setOnClickListener(v->{
            if(!run.isEnabled()||receiveAddress.getVisibility()!=View.VISIBLE||!beforeWalletAction())return;
            android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if(cm!=null){cm.setPrimaryClip(android.content.ClipData.newPlainText("Test receiving address",receiveAddress.getText()));Toast.makeText(this,"Test address copied",Toast.LENGTH_SHORT).show();}
        });
        recovery=new RecoveryPanel(this,card(column),run);'''),
    ('super.onCreate(state);','super.onCreate(null);'),
    ('if(!loaded||!run.isEnabled())return;','if(!loaded||!run.isEnabled()||!beforeWalletAction())return;'),
    ('if(!sendButton.isEnabled()||!disclosure.isChecked()||reviewedRecipient.isEmpty())return;','if(!sendButton.isEnabled()||!disclosure.isChecked()||reviewedRecipient.isEmpty()||!run.isEnabled()||!beforeWalletAction())return;'),
    ('if(!submitButton.isEnabled()||!run.isEnabled())return;','if(!submitButton.isEnabled()||!run.isEnabled()||!beforeWalletAction())return;'),
    ('boolean pending=false,attempted=false;','boolean pending=false,attempted=false,backup=false;'),
    ('pending=opened.pending;attempted=opened.attempted;','pending=opened.pending;attempted=opened.attempted;\n                try{backup=LabVault.backupVerified(this);}catch(Exception ignored){}'),
    ('final boolean hasPending=pending,wasAttempted=attempted;','final boolean hasPending=pending,wasAttempted=attempted,backupVerified=backup;'),
    ('}else{receiveState.setText("Address unavailable · wallet remains locked");}\n                run.setEnabled(true);','}else{receiveState.setText("Address unavailable · wallet remains locked");}\n                recovery.opened(storageResult.startsWith("PASS")&&!verifiedAddress.isEmpty(),backupVerified);\n                run.setEnabled(true);'),
    ('@Override protected void onResume(){super.onResume();if(enrollment!=null)enrollment.resumed();}','''boolean beforeWalletAction(){return recovery==null||recovery.beforeWalletAction();}
    boolean recoveryAllowed(){return enrollment==null||enrollment.recoveryAllowed();}
    void refreshRecovery(){if(recovery!=null)recovery.refresh();}
    private void walletEnabled(boolean enabled){
        run.setEnabled(enabled);
        if(copyAddress!=null)copyAddress.setEnabled(enabled&&receiveAddress.getVisibility()==View.VISIBLE);
        if(enrollment!=null)enrollment.walletStateChanged();
        refreshRecovery();
    }
    @Override protected void onResume(){super.onResume();if(enrollment!=null)enrollment.resumed();if(recovery!=null)recovery.resumed();}
    @Override public void onWindowFocusChanged(boolean hasFocus){super.onWindowFocusChanged(hasFocus);if(recovery!=null)recovery.focus(hasFocus);}'''),
    ('@Override protected void onPause(){if(enrollment!=null)enrollment.paused();super.onPause();}','@Override protected void onPause(){if(recovery!=null)recovery.paused();if(enrollment!=null)enrollment.paused();super.onPause();}'),
    ('@Override protected void onDestroy(){if(enrollment!=null)enrollment.destroyed();super.onDestroy();}','@Override protected void onDestroy(){if(recovery!=null)recovery.destroyed();if(enrollment!=null)enrollment.destroyed();super.onDestroy();}')
])
p=mobile/"WalletLab.java";s=p.read_text();s=s.replace("run.setEnabled(false);","walletEnabled(false);").replace("run.setEnabled(true);","walletEnabled(true);")
p.write_text(s)
change("EnrollmentPanel.java",[
    ('    private void refresh(){','    boolean recoveryAllowed(){return ready&&!busy&&pending==null;}\n    void walletStateChanged(){refresh();}\n    private boolean clearRecovery(){return ((WalletLab)activity).beforeWalletAction();}\n    private void refresh(){'),
    ('preview.setVisibility(visibility);fingerprint.setVisibility(visibility);confirm.setVisibility(visibility);cancel.setVisibility(visibility);','preview.setVisibility(visibility);fingerprint.setVisibility(visibility);confirm.setVisibility(visibility);cancel.setVisibility(visibility);\n        ((WalletLab)activity).refreshRecovery();'),
    ('if(!ready||!foreground||busy||locked()||!wallet.isEnabled())return;','if(!ready||!foreground||busy||locked()||!wallet.isEnabled()||!clearRecovery())return;'),
    ('if(raw==null||!ready||!foreground||busy||locked()||!wallet.isEnabled())throw','if(raw==null||!ready||!foreground||busy||locked()||!wallet.isEnabled()||!clearRecovery())throw'),
    ('if(!ready||!foreground||busy||locked()||pending==null||!wallet.isEnabled())return;','if(!ready||!foreground||busy||locked()||pending==null||!wallet.isEnabled()||!clearRecovery())return;')
])
# Existing pairing instrumentation preserved, add verified backup flow before
# node enrollment and verify the same recovery marker/address on every phase.
p=mobile/"WalletLabInstrumentation.java";s=p.read_text()
backup=(root/"mobile-backup"/"WalletLabInstrumentation.java").read_text()
helper=backup[backup.index("    private static View text("):backup.index("    @Override public void onStart()")]
# exact original copy/paste helpers, no added logging of any words.
at=s.index("    @Override public void onStart()")
s=s[:at]+helper+(source/"backup-instrumentation.java").read_text()+"\n"+s[at:]
s=s.replace("private String pairStage=\"start\";","private String pairStage=\"start\";\n    private String stage=\"backup-start\";")
s=s.replace('"create","enroll","send_review"','"create","backup_reopen","enroll","send_review"')
needle='            File pending = new File(getTargetContext().getNoBackupFilesDir(),"ci-public-send.json");'
assert s.count(needle)==1
s=s.replace(needle,'''            if("create".equals(phaseName)||"backup_reopen".equals(phaseName)){
                backupFlow(lab,record,result);
            }else{
                pairStage="same-backup-marker";
                require(LabVault.backupVerified(lab),"verified backup missing");
                await(lab,"backup-state","Backup verified on this device");
                require(value(lab,"backup-words").isEmpty()&&value(lab,"backup-entry").isEmpty(),"recovery text visible");
            }
'''+needle)
s=s.replace('phaseName+" / "+pairStage+" / "+e.getClass().getSimpleName()','phaseName+" / "+pairStage+" / "+stage+" / "+e.getClass().getSimpleName()')
# Cross-panel recovery regression and helper imports.
s=s.replace("import android.content.Intent;","import android.content.Intent;\nimport android.content.ClipData;\nimport android.content.ClipboardManager;\nimport android.os.PersistableBundle;\nimport android.widget.CheckBox;\nimport android.widget.EditText;")
s=s.replace('pairStage="malformed";byte[] malformed=raw.clone();','pairStage="clear_recovery_before_pair";awaitFocus(lab);show(lab);awaitWords(lab);\n            pairStage="malformed";byte[] malformed=raw.clone();')
s=s.replace('pairStatus(lab,"Private test pairing rejected");require(!encrypted.exists()','pairStatus(lab,"Private test pairing rejected");require(value(lab,"backup-words").isEmpty(),"pair preview retained words");require(!encrypted.exists()',1)
s=s.replace('pairStage="cancel";pairPreview(lab,raw);pairStatus(lab,"Review private test pairing");','pairStage="cancel";pairPreview(lab,raw);pairStatus(lab,"Review private test pairing");\n            runOnMainSync(()->{View b=findText(lab.getWindow().getDecorView(),"Verify test backup",false);require(b!=null&&!b.isEnabled(),"recovery available during pairing review");});')
s=s.replace('pairStage="replacement";boolean rejected=false;','require(LabVault.backupVerified(lab),"pairing changed recovery marker");\n            pairStage="replacement";boolean rejected=false;')
p.write_text(s)
print("TRIDENT_INTEGRATED_PRIVATE_TEST_WALLET_VARIANT_GENERATED")
