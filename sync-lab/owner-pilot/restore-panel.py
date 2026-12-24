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

# Apply only to the private Android variant. The public Voyage asset is immutable.
path = mobile / "WalletLab.java"
s = path.read_text()
change('TextView mode=label(', 'welcomeScreen(column);\n        TextView mode=label(')
change('run.setText("Open test wallet");','run.setText("Checking wallet…");run.setTag("wallet-primary");run.setEnabled(false);')
change('run.setOnClickListener(v->openWallet());','''diagnostics=checks;walletViews=new View[]{mode,portfolio,pilotPair,pilotReceive,pilotSend,pilotRecovery,checks};
        for(View view:walletViews)view.setVisibility(View.GONE);
        if(!loaded){run.setVisibility(View.GONE);welcomeDetail.setText("Wallet unavailable on this device.");}
        run.setOnClickListener(v->openWallet());''')
change('openedOrOpening=true;restoreStart', '''final boolean createRequested=creating;
        run.setText(createRequested?"Creating wallet…":"Opening wallet…");
        openedOrOpening=true;restoreStart''')
change('LabVault.check(this);','LabVault.check(this,createRequested);')
change('if(storageResult.startsWith("PASS")&&!verifiedAddress.isEmpty())jumpAfterOpen();',
       'finishSetup(storageResult.startsWith("PASS")&&!verifiedAddress.isEmpty(),backupVerified,hasPending,!verifiedReceipt.isEmpty());')
path.write_text(s)

path = mobile / "LabVault.java"
s = path.read_text()
change('Opened check(Context context) throws Exception {','Opened check(Context context,boolean createRequested) throws Exception {')
change('require(hasFile==hasKey);','require(hasFile==hasKey && createRequested!=hasFile);')
path.write_text(s)

path = mobile / "RecoveryPanel.java"
s = path.read_text()
change('"Recovery rehearsal"', '"Back up your wallet"')
change('Use only disposable test words.', 'Keep these disposable test words private.')
change('if(verified)clearOwnClip();', 'if(verified){clearOwnClip();activity.backupComplete();}')
path.write_text(s)

path = mobile / "WalletLabInstrumentation.java"
s = path.read_text()
change('LabVault.check(lab);','LabVault.check(lab,false);')
change('findText(protectedWallet.getWindow().getDecorView(),"Open test wallet",false)',
       'protectedWallet.getWindow().getDecorView().findViewWithTag("wallet-primary")')
change('text(root,"Open test wallet").isEnabled()', 'text(root,"Create wallet").isEnabled()&&!text(root,"Create wallet").isShown()')
change('findText(root,"Open test wallet",false)', 'findText(root,primaryLabel,false)')
s=s.replace('"Restore test wallet"','"Restore wallet"')
s=s.replace('awaitEnabled(lab,"Open test wallet");','awaitEnabled(lab,primaryLabel);')
change('            awaitEnabled(lab,primaryLabel);\n            if', '''            final String primaryLabel="create".equals(phaseName)?"Create wallet":"Open wallet";
            awaitEnabled(lab,primaryLabel);
            runOnMainSync(()->{
                View root=lab.getWindow().getDecorView();
                require(!text(root,"WALLET BALANCE").isShown()&&!text(root,"LOCAL WALLET CHECKS").isShown(),"premature dashboard");
                require(text(root,"Restore wallet").isShown()=="create".equals(phaseName),"wrong setup choices");
            });
            if''')
change('click(lab,"Cancel restore");\n                require(LabVault', '''runOnMainSync(()->require(!text(lab.getWindow().getDecorView(),primaryLabel).isShown(),"create visible during restore"));
                click(lab,"Cancel restore");
                require(LabVault''')
path.write_text(s)

# A WebView can publish accessibility bounds while a tab transition is
# still moving. Require a stable target before injecting a single real tap.
change('''        android.view.accessibility.AccessibilityNodeInfo n=null;
        for(int i=0;i<100;i++){
            android.view.accessibility.AccessibilityNodeInfo root=ui.getRootInActiveWindow();
            if(root!=null&&getTargetContext().getPackageName().contentEquals(root.getPackageName()))n=pilotFind(root,label,prefix,0);
            if(n!=null)break;SystemClock.sleep(100);
        }
        require(n!=null,"approved visible control not found");
        android.graphics.Rect r=new android.graphics.Rect();n.getBoundsInScreen(r);''','''        android.graphics.Rect r=new android.graphics.Rect();
        int stable=0;
        for(int i=0;i<100;i++){
            SystemClock.sleep(100);
            android.view.accessibility.AccessibilityNodeInfo root=ui.getRootInActiveWindow();
            android.view.accessibility.AccessibilityNodeInfo n=root!=null&&getTargetContext().getPackageName().contentEquals(root.getPackageName())?pilotFind(root,label,prefix,0):null;
            if(n==null||!n.refresh()||!n.isVisibleToUser()||!n.isEnabled()){stable=0;continue;}
            android.graphics.Rect next=new android.graphics.Rect();n.getBoundsInScreen(next);
            stable=next.equals(r)&&!next.isEmpty()?stable+1:0;
            r.set(next);
            if(stable>=4)break;
        }
        require(stable>=4,"approved control did not settle");''')
path.write_text(s)

# Ensure the ordinary user can reach each screen without provisioning a node.
change('                backupFlow(lab,record,result);','''                awaitFocus(lab);
                runOnMainSync(()->{
                    View root=lab.getWindow().getDecorView();
                    require(text(root,"create".equals(phaseName)?"Wallet created":"Wallet open").isShown(),"missing success");
                    require(!text(root,"Choose private test pairing file").isShown(),"picker on wallet home");
                    require(!text(root,"Prepare 0.09 test NPT").isShown(),"inactive payment on wallet home");
                    require(!text(root,"Review test payment").isShown(),"unverified payment offered");
                });
                click(lab,"Receive");
                runOnMainSync(()->require(text(lab.getWindow().getDecorView(),"Copy test address").isShown(),"missing address action"));
                click(lab,"Back to wallet");
                click(lab,"create".equals(phaseName)?"Back up wallet":"Manage backup");
                runOnMainSync(()->require(text(lab.getWindow().getDecorView(),"Copy address for backup").isShown(),"missing backup address"));
                backupFlow(lab,record,result);''')
change('private void verifyEnrollment(Activity lab,File cursor)throws Exception{','''private void verifyEnrollment(Activity lab,File cursor)throws Exception{
      click(lab,"Developer tools");
      runOnMainSync(()->require(text(lab.getWindow().getDecorView(),"Choose private test pairing file").isShown(),"pairing inaccessible"));''')
path.write_text(s)

path = mobile / "WalletLab.java"
s = path.read_text()
change('locked.addView(label("Wallet actions",18,PALE));','')
change('receiveState.setText("Native receiving address · index 0")','receiveState.setText("Your test address")')
change('locked.addView(label("Swap and mining locked pending secure node integration.",13,MUTED));','')
start=s.index("    private void jumpAfterOpen()")
end=s.index("    boolean beforeWalletAction()",start)
s=s[:start]+s[end:]
assert "jumpAfterOpen()" not in s
path.write_text(s)

# Display only the current step of the fixed test payment.
change('private void walletEnabled(boolean enabled){','''private void walletEnabled(boolean enabled){
        disclosure.setVisibility(disclosure.isEnabled()?View.VISIBLE:View.GONE);
        sendButton.setVisibility(disclosure.isEnabled()?View.VISIBLE:View.GONE);
        submitButton.setVisibility(submitButton.isEnabled()?View.VISIBLE:View.GONE);''')
path.write_text(s)
