#!/usr/bin/env python3
"""Attach native regtest restore after the private pilot overlays."""
from pathlib import Path
here = Path(__file__).resolve().parent
mobile = here.parents[1] / "mobile-native"
path = mobile / "WalletLab.java"
s = path.read_text()
assert "org.lionshare.trident.walletpilot" in (mobile / "build.gradle").read_text()

def change(old, new):
    global s
    assert s.count(old) == 1, old[:50]
    s = s.replace(old, new)

change("PilotNativeStyle.button(run,true);","PilotNativeStyle.button(run,true);\n        installRestore(column);")
change("if(loaded)enrollment.ready();","if(loaded){enrollment.ready();offerRestore();}")
change("    private void openWallet(){",(here / "restore-panel.java").read_text()+"\n    private void openWallet(){")
change('walletEnabled(false);status.setText("Running native check',
       'openedOrOpening=true;restoreStart.setVisibility(View.GONE);restoreStatus.setVisibility(View.GONE);\n        walletEnabled(false);status.setText("Running native check')
change("super.onWindowFocusChanged(hasFocus);","super.onWindowFocusChanged(hasFocus);if(!hasFocus)forgetRestore();")
change("void onPause(){","void onPause(){forgetRestore();")
change("void onDestroy(){","void onDestroy(){forgetRestore();")
path.write_text(s)
print("TRIDENT_OWNER_OFFLINE_RESTORE_ATTACHED")

path = mobile / "LabVault.java"
s = path.read_text()
change('require(!new File(base.getPath()+".new").exists());',
       'require(restorationAvailable(context));')
path.write_text(s)

path = mobile / "WalletLabInstrumentation.java"
s = path.read_text()
anchor = '            AtomicReference<String> phase = new AtomicReference<>("not ready");'
change(anchor,'''            awaitEnabled(lab,"Open test wallet");
            if("create".equals(phaseName)){
                awaitFocus(lab);
                awaitEnabled(lab,"Restore test wallet");
                click(lab,"Restore test wallet");
                click(lab,"Cancel restore");
                require(LabVault.restorationAvailable(lab),"cancel modified owner storage");
                awaitEnabled(lab,"Open test wallet");
            }
'''+anchor)
path.write_text(s)
