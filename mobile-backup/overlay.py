#!/usr/bin/env python3
"""Generate offline owner test preview, no network, no send or import UI."""
from pathlib import Path
import shutil
root=Path(__file__).resolve().parent.parent
mobile=root/"mobile-native"
source=root/"mobile-backup"
def replace(name,pairs):
    p=mobile/name
    s=p.read_text()
    for old,new in pairs:
        if s.count(old)!=1:raise RuntimeError(f"unexpected baseline {name}: {old[:54]}")
        s=s.replace(old,new)
    p.write_text(s)
shutil.copy(source/"WalletLab.java",mobile)
shutil.copy(source/"WalletLabInstrumentation.java",mobile)
p=mobile/"LabVault.java"
s=p.read_text()
start=s.index('                String receipt="",recipient="",tip="";')
end=s.index('            } finally { Arrays.fill(seed',start)
s=s[:start]+'''                require(reviewedRecipient==null);
                return new Opened(created,address,"","","",false);
'''+s[end:]
start=s.index('    static synchronized void prepareTestSend')
s=s[:start]+(source/"vault-extra.java").read_text()+"\n}\n"
p.write_text(s)
p=mobile/"jni.rs"
p.write_text(p.read_text()+"\n"+(source/"backup.rs").read_text())
replace("AndroidManifest.xml",[("TRIDENT Wallet Lab","TRIDENT Test Wallet")])
replace("build.gradle",[
    ("applicationId 'org.lionshare.trident.walletlab'","applicationId 'org.lionshare.trident.walletpreview'"),
    ("testApplicationId 'org.lionshare.trident.walletlab.test'","testApplicationId 'org.lionshare.trident.walletpreview.test'"),
    ("versionCode 5","versionCode 8"),("versionName '0.4-native-lab.5'","versionName '0.4-backup-preview.8'")
])
replace("verify-package.py",[
    ('gradle) == [pkg], "Application ID differs"','gradle) == ["org.lionshare.trident.walletpreview"], "Application ID differs"'),
    ('"nativeBuildTestSend","nativeVerifyTestSendInclusion")','"nativeBuildTestSend","nativeVerifyTestSendInclusion","nativeBackupPhrase","nativeVerifyBackupPhrase")')
])
replace("build-apk.sh",[
    ("package: name='org.lionshare.trident.walletlab'","package: name='org.lionshare.trident.walletpreview'"),
    ('    cp "$native" "$dir/lib/$abi/"',"""    grep -F 'Java_org_lionshare_trident_walletlab_WalletLab_nativeBackupPhrase' "$dir/symbols-$abi.txt"
    grep -F 'Java_org_lionshare_trident_walletlab_WalletLab_nativeVerifyBackupPhrase' "$dir/symbols-$abi.txt"
    cp "$native" "$dir/lib/$abi/" """)
])
print("TRIDENT_PRIVATE_OFFLINE_BACKUP_VARIANT_GENERATED")
