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
print("TRIDENT_DISPOSABLE_PRIVATE_ENROLLMENT_VARIANT_GENERATED")
