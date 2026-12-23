#!/usr/bin/env python3
"""Append approved public shell to already-generated owner-pilot; never run base twice."""
from pathlib import Path
import shutil,subprocess
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
source=root/"sync-lab"/"owner-ui"
def change(name,old,new):
    p=mobile/name;s=p.read_text()
    assert s.count(old)==1,(name,old[:80],s.count(old))
    p.write_text(s.replace(old,new))
# Called only after verified owner-pilot overlay; retains crypto and direct CI phase tests.
assert "org.lionshare.trident.walletpilot" in (mobile/"build.gradle").read_text()
shutil.copy(source/"PilotVoyage.java",mobile/"PilotVoyage.java")
subprocess.run(["node",str(source/"prepare.cjs")],check=True,cwd=root)
change("AndroidManifest.xml",'android:name="org.lionshare.trident.walletlab.WalletLab" android:exported="true"', 'android:name="org.lionshare.trident.walletlab.PilotVoyage" android:exported="true"')
change("AndroidManifest.xml","        </activity>","        </activity>\n        <activity android:name=\"org.lionshare.trident.walletlab.WalletLab\" android:exported=\"false\" />")
change("verify-package.py",'assert manifest.find("application/activity").get(name) == pkg + ".WalletLab", "Manifest launcher differs"','''assert manifest.find("application/activity").get(name) == pkg + ".PilotVoyage", "Manifest launcher differs"
activities=manifest.findall("application/activity")
assert len(activities)==2
wallet=next(a for a in activities if a.get(name)==pkg+".WalletLab")
assert wallet.get("{http://schemas.android.com/apk/res/android}exported")=="false" and wallet.find("intent-filter") is None
assert re.findall(r"^package\\s+([\\w.]+);",(root/"PilotVoyage.java").read_text(),re.M)==[pkg]
''')
change("build-apk.sh","cp mobile-native/WalletLab.java ","cp mobile-native/PilotVoyage.java mobile-native/WalletLab.java ")
change("build-apk.sh",'cp mobile-native/AndroidManifest.xml "$project/src/main/"','''cp mobile-native/AndroidManifest.xml "$project/src/main/"
mkdir -p "$project/src/main/assets"
cp mobile-native/pilot-assets/pilot-voyage.html "$project/src/main/assets/"''')
change("build-apk.sh","launchable-activity: name='org.lionshare.trident.walletlab.WalletLab'","launchable-activity: name='org.lionshare.trident.walletlab.PilotVoyage'")
change("build-apk.sh",'''grep -F "'Lorg/lionshare/trident/walletlab/WalletLab;'" "$dir/app-classes.txt"''','''grep -F "'Lorg/lionshare/trident/walletlab/WalletLab;'" "$dir/app-classes.txt"
grep -F "'Lorg/lionshare/trident/walletlab/PilotVoyage;'" "$dir/app-classes.txt"
grep -Fx "assets/pilot-voyage.html" "$dir/apk-entries.txt"''')
# Add passive section scroll hints only, no wallet data or auto-mutation.
change("WalletLab.java","    private Button copyAddress;","    private Button copyAddress;\n    private ScrollView pilotScroll;\n    private View pilotReceive,pilotSend,pilotPair,pilotRecovery;\n    private String pilotSection;")
change("WalletLab.java","super.onCreate(null);","super.onCreate(null);\n        String hint=getIntent().getStringExtra(PilotVoyage.SECTION);\n        pilotSection=java.util.Arrays.asList(\"receive\",\"send\",\"pair\",\"recovery\").contains(hint)?hint:null;")
change("WalletLab.java","ScrollView scroll=new ScrollView(this);","ScrollView scroll=new ScrollView(this);pilotScroll=scroll;")
change("WalletLab.java","LinearLayout receive=card(column);","LinearLayout receive=card(column);pilotReceive=receive;")
change("WalletLab.java","LinearLayout locked=card(column);","LinearLayout locked=card(column);pilotSend=locked;")
change("WalletLab.java","enrollment=new EnrollmentPanel(this,card(column),run);","LinearLayout pilotPairBox=card(column);pilotPair=pilotPairBox;enrollment=new EnrollmentPanel(this,pilotPairBox,run);")
change("WalletLab.java","recovery=new RecoveryPanel(this,card(column),run);","LinearLayout pilotRecoveryBox=card(column);pilotRecovery=pilotRecoveryBox;recovery=new RecoveryPanel(this,pilotRecoveryBox,run);")
change("WalletLab.java",'''recovery.opened(storageResult.startsWith("PASS")&&!verifiedAddress.isEmpty(),backupVerified);
                walletEnabled(true);''','''recovery.opened(storageResult.startsWith("PASS")&&!verifiedAddress.isEmpty(),backupVerified);
                walletEnabled(true);
                if(storageResult.startsWith("PASS")&&!verifiedAddress.isEmpty())jumpAfterOpen();''')
change("WalletLab.java","    boolean beforeWalletAction(){",'''    private void jumpAfterOpen(){
        if(pilotSection==null||pilotScroll==null)return;
        View target="receive".equals(pilotSection)?pilotReceive:"send".equals(pilotSection)?pilotSend:"pair".equals(pilotSection)?pilotPair:pilotRecovery;
        pilotSection=null;
        if(target!=null)pilotScroll.post(()->pilotScroll.smoothScrollTo(0,target.getTop()));
    }
    boolean beforeWalletAction(){''')
# Exercise the installed shell in one added phase of the existing owner-pilot CI.
p=mobile/"WalletLabInstrumentation.java";s=p.read_text()
needle="    @Override public void onStart() {"
assert s.count(needle)==1
s=s.replace(needle,(source/"shell-instrumentation.java").read_text()+"\n"+needle)
needle='            File record=new File(getTargetContext().getNoBackupFilesDir(),LabVault.FILE);'
assert s.count(needle)==1
s=s.replace(needle,'''            if("shell_nav".equals(phaseName)){
                verifyPilotShell();
                result.putString("pilot_shell_result","TRIDENT_ANDROID_APPROVED_PILOT_NATIVE_LINK_OK");
                result.putString("receipt_state","unavailable");
                result.putString("storage_phase","shell_nav");
                result.putString("sync_result","TRIDENT_ANDROID_PRIVATE_ENROLLMENT_PHASE_OK");
                result.putString("stream","\\nTRIDENT_ANDROID_APPROVED_PILOT_NATIVE_LINK_OK\\n");
                finish(Activity.RESULT_OK,result);return;
            }
'''+needle)
p.write_text(s)
p=root/"sync-lab"/"owner-pilot"/"check.sh";s=p.read_text()
needle='    # Keep log outside the fixture before starting the isolated node harness.'
assert s.count(needle)==1
s=s.replace(needle,'''    if [[ "$name" == shell_nav ]]; then grep -Fx 'INSTRUMENTATION_RESULT: pilot_shell_result=TRIDENT_ANDROID_APPROVED_PILOT_NATIVE_LINK_OK' "$fixture/instrument-$name.log"; fi
'''+needle)
needle='phase create unavailable none'
assert s.count(needle)==1
capture='''phase shell_nav unavailable none
mkdir -p pilot-demo-evidence
adb exec-out run-as "$package" cat no_backup/ci-ui-home.png > pilot-demo-evidence/TRIDENT-Home.png
adb exec-out run-as "$package" cat no_backup/ci-ui-pay.png > pilot-demo-evidence/TRIDENT-Pay.png
python3 -c 'import pathlib,struct; files=list(pathlib.Path("pilot-demo-evidence").glob("*.png")); assert len(files)==2; assert all(p.read_bytes()[:8]==bytes.fromhex("89504e470d0a1a0a") and 0<struct.unpack(">II",p.read_bytes()[16:24])[0]<=4096 and 0<struct.unpack(">II",p.read_bytes()[16:24])[1]<=4096 for p in files)'
adb shell "run-as $package rm -f no_backup/ci-ui-home.png no_backup/ci-ui-pay.png"
'''
p.write_text(s.replace(needle,capture+needle))
print("TRIDENT_APPROVED_NATIVE_PILOT_SHELL_APPENDED")
