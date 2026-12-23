#!/usr/bin/env python3
"""Combined owner lifecycle, secure backup and actual Android picker. Never publish this APK."""
from pathlib import Path
import runpy
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
runpy.run_path(str(root/"sync-lab"/"wallet-beta"/"overlay.py"))
for name in ("build.gradle","verify-package.py","build-apk.sh"):
    p=mobile/name
    text=p.read_text()
    assert "org.lionshare.trident.walletbeta" in text
    p.write_text(text.replace("org.lionshare.trident.walletbeta","org.lionshare.trident.walletpilot"))
p=mobile/"AndroidManifest.xml";s=p.read_text()
assert s.count("TRIDENT Private Test Wallet")==1
p.write_text(s.replace("TRIDENT Private Test Wallet","TRIDENT Private Owner Pilot"))
p=mobile/"device-send.cjs";s=p.read_text()
for old,new in [
    ('i<240&&!fs.existsSync(file)','i<900&&!fs.existsSync(file)'),
    ("fs.mkdtempSync(path.join(os.tmpdir(),'trident-mobile-regtest-'))","fs.mkdtempSync(path.join(destination,'trident-mobile-regtest-'))")
]:
    assert s.count(old)==1
    s=s.replace(old,new)
published="    fs.renameSync(path.join(destination,'checkpoint-'+height+'.tmp'),path.join(destination,'checkpoint-'+height+'.json'));"
assert s.count(published)==1
s=s.replace(published,published+"\n    console.log('TRIDENT_OWNER_CHECKPOINT_PUBLISHED_HEIGHT_'+height);")
p.write_text(s)
# Replace only generated enroll method, preserving the integrated backup helpers.
p=mobile/"WalletLabInstrumentation.java";s=p.read_text()
needle='    private void verifyEnrollment(Activity lab,File cursor)throws Exception{'
assert s.count(needle)==1
start=s.index(needle)
# The verified baseline method contains no braces in quoted strings.
brace=s.index("{",start);depth=0;end=None
for i in range(brace,len(s)):
    if s[i]=="{":depth+=1
    elif s[i]=="}":
        depth-=1
        if depth==0:
            end=i+1;break
assert end is not None
old=s[start:end]
assert "pairPreview(lab,raw)" in old and "pairing reopen failed" in old
helper=(root/"sync-lab"/"owner-pilot"/"picker-instrumentation.java").read_text().rstrip()
s=s[:start]+helper+s[end:]
old='if("enroll".equals(phaseName)){verifyEnrollment(lab,cursor);result.putString("enrollment_state","TRIDENT_ANDROID_EXPLICIT_PAIRING_CONFIRMED");}'
new='if("enroll".equals(phaseName)){verifyEnrollment(lab,cursor);result.putString("enrollment_state","TRIDENT_ANDROID_EXPLICIT_PAIRING_CONFIRMED");result.putString("picker_result","TRIDENT_ANDROID_REAL_DOCUMENT_PICKER_OK");}'
assert s.count(old)==1
p.write_text(s.replace(old,new))
runpy.run_path(str(root/"sync-lab"/"pairing-expiry"/"overlay.py"))
runpy.run_path(str(root/"sync-lab"/"owner-ui"/"append.py"))
runpy.run_path(str(root/"sync-lab"/"owner-ui"/"native-style.py"))
runpy.run_path(str(root/"sync-lab"/"pilot-restore"/"overlay.py"))
runpy.run_path(str(root/"sync-lab"/"owner-pilot"/"paper.py"))
runpy.run_path(str(root/"sync-lab"/"owner-pilot"/"restore-panel.py"))
print("TRIDENT_DISPOSABLE_OWNER_PILOT_PICKER_EXPIRY_VARIANT_GENERATED")

# This private checkpoint uses a distinct app ID to preserve previous test
# vaults across changes of ephemeral CI signing certificates. Keep the JNI
# package unchanged. Generate both app and instrumentation from the same ID.
old_id = "org.lionshare.trident.walletpilot"
new_id = "org.lionshare.trident.walletpilot044"
for path in (mobile/"build.gradle", mobile/"verify-package.py", mobile/"build-apk.sh",
             mobile/"LabVault.java", root/"sync-lab"/"owner-pilot"/"check.sh"):
    text = path.read_text()
    assert old_id in text and new_id not in text
    path.write_text(text.replace(old_id, new_id))
p = mobile/"build.gradle"
text = p.read_text()
assert "versionCode 7" in text and "versionName '0.4-sync-lab.7'" in text
p.write_text(text.replace("versionCode 7","versionCode 44").replace("versionName '0.4-sync-lab.7'","versionName '0.4.4'"))
p = mobile/"AndroidManifest.xml"
text = p.read_text()
assert text.count("TRIDENT Private Owner Pilot")==1
p.write_text(text.replace("TRIDENT Private Owner Pilot","TRIDENT 0.4.4"))
print("TRIDENT_PRIVATE_044_SIDE_BY_SIDE_PACKAGE_READY")
