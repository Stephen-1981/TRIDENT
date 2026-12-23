private boolean docsRoot(android.view.accessibility.AccessibilityNodeInfo n){
    if(n==null)return false;
    String p=String.valueOf(n.getPackageName());
    return p.equals("com.android.documentsui")||p.equals("com.google.android.documentsui");
}
private android.view.accessibility.AccessibilityNodeInfo docsFind(android.view.accessibility.AccessibilityNodeInfo n,String exact,int depth){
    if(n==null||depth>32)return null;
    if(exact.contentEquals(n.getText()==null?"":n.getText())||exact.contentEquals(n.getContentDescription()==null?"":n.getContentDescription()))return n;
    for(int i=0;i<n.getChildCount();i++){
        android.view.accessibility.AccessibilityNodeInfo f=docsFind(n.getChild(i),exact,depth+1);
        if(f!=null)return f;
    }
    return null;
}
private boolean docsClick(android.app.UiAutomation ui,String exact){
    android.view.accessibility.AccessibilityNodeInfo r=ui.getRootInActiveWindow();
    if(!docsRoot(r))return false;
    android.view.accessibility.AccessibilityNodeInfo n=docsFind(r,exact,0);
    while(n!=null){
        if(n.isVisibleToUser()&&n.isEnabled()&&n.isClickable()&&n.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK))return true;
        n=n.getParent();
    }
    return false;
}
private void docsAwait(android.app.UiAutomation ui){
    for(int i=0;i<60;i++){if(docsRoot(ui.getRootInActiveWindow()))return;SystemClock.sleep(100);}
    throw new AssertionError("local DocumentsUI not reached");
}
private void waitChoose(Activity lab){
    AtomicReference<Boolean> enabled=new AtomicReference<>(false);
    for(int i=0;i<50;i++){
        runOnMainSync(()->{View q=findText(lab.getWindow().getDecorView(),"Choose private test pairing file",false);enabled.set(q instanceof Button&&q.isEnabled());});
        if(enabled.get())return;
        SystemClock.sleep(100);
    }
    throw new AssertionError("picker control remains unavailable");
}
private void docsSelect(Activity lab,String filename){
    waitChoose(lab);
    android.app.UiAutomation ui=getUiAutomation();
    pairClick(lab,"Choose private test pairing file");
    docsAwait(ui);
    for(int i=0;i<30;i++){
        if(docsClick(ui,filename)){awaitFocus(lab);return;}
        SystemClock.sleep(100);
    }
    require(docsClick(ui,"Show roots")||docsClick(ui,"Open navigation drawer"),"Downloads navigation missing");
    boolean downloads=false;
    for(int i=0;i<40;i++){if(docsClick(ui,"Downloads")){downloads=true;break;}SystemClock.sleep(100);}
    require(downloads,"local Downloads missing");
    for(int i=0;i<80;i++){
        if(docsClick(ui,filename)){awaitFocus(lab);return;}
        SystemClock.sleep(100);
    }
    throw new AssertionError("fixture file unavailable in local Downloads");
}
private void docsCancel(Activity lab){
    waitChoose(lab);
    android.app.UiAutomation ui=getUiAutomation();
    pairClick(lab,"Choose private test pairing file");
    docsAwait(ui);
    require(ui.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK),"picker cancel unavailable");
    awaitFocus(lab);
    pairStatus(lab,"Pairing cancelled");
}
private void noPickerCommit(Activity lab,File cursor,File encrypted)throws Exception{
    require(!encrypted.exists()&&!EnrollmentStore.locked(lab)&&!cursor.exists(),"picker changed pair/cursor before valid confirmation");
}
private void verifyEnrollment(Activity lab,File cursor)throws Exception{
    File dir=getTargetContext().getNoBackupFilesDir(),input=new File(dir,"ci-enrollment-input"),hash=new File(dir,"ci-enrollment-fingerprint"),encrypted=new File(dir,EnrollmentStore.FILE);
    require(!input.exists(),"picker phase must not have raw fixture shortcut");
    String expected=new String(Files.readAllBytes(hash.toPath()),StandardCharsets.US_ASCII).trim();
    require(expected.matches("[0-9a-f]{64}"),"invalid independent fingerprint");
    try{
      noPickerCommit(lab,cursor,encrypted);require(EnrollmentStore.open(lab)==null,"initial pair exists");
      pairStage="real_picker_cancel";docsCancel(lab);noPickerCommit(lab,cursor,encrypted);
      pairStage="real_picker_malformed";docsSelect(lab,"trident-qa-invalid.bin");pairStatus(lab,"Private test pairing rejected");noPickerCommit(lab,cursor,encrypted);
      // A distinct status before oversized selection prevents stale prior rejection being accepted.
      pairStage="real_picker_cancel_after_invalid";docsCancel(lab);noPickerCommit(lab,cursor,encrypted);
      pairStage="real_picker_oversize";docsSelect(lab,"trident-qa-oversize.bin");pairStatus(lab,"Private test pairing rejected");noPickerCommit(lab,cursor,encrypted);
      pairStage="real_picker_clear_recovery";awaitFocus(lab);show(lab);awaitWords(lab);
      docsSelect(lab,"trident-qa-pair.bin");pairStatus(lab,"Review private test pairing");
      require(value(lab,"backup-words").isEmpty()&&value(lab,"backup-entry").isEmpty(),"picker retained recovery words");
      runOnMainSync(()->{View b=findText(lab.getWindow().getDecorView(),"Verify test backup",false);require(b!=null&&!b.isEnabled(),"recovery available during pairing review");});
      noPickerCommit(lab,cursor,encrypted);pairClick(lab,"Cancel pairing");pairStatus(lab,"Pairing cancelled");noPickerCommit(lab,cursor,encrypted);
      pairStage="real_picker_wrong_fingerprint";docsSelect(lab,"trident-qa-pair.bin");pairStatus(lab,"Review private test pairing");pairFingerprint(lab,expected.substring(0,63)+(expected.endsWith("0")?"1":"0"));pairClick(lab,"Confirm private test pairing");pairStatus(lab,"Private test pairing rejected");noPickerCommit(lab,cursor,encrypted);
      pairStage="real_picker_confirm";docsSelect(lab,"trident-qa-pair.bin");pairStatus(lab,"Review private test pairing");noPickerCommit(lab,cursor,encrypted);
      pairFingerprint(lab,expected);pairClick(lab,"Confirm private test pairing");pairStatus(lab,"Private test node paired");
      require(encrypted.isFile()&&EnrollmentStore.locked(lab)&&!cursor.exists(),"picker commit or no-request gate failed");
      PairingEnvelope pair=EnrollmentStore.open(lab);require(pair!=null&&pair.fingerprint.equals(expected),"pairing reopen failed");
      byte[] token=pair.token();pair.clearToken();byte[] cipher=Files.readAllBytes(encrypted.toPath());
      try {
          String ascii=new String(cipher,StandardCharsets.ISO_8859_1);StringBuilder tokenHex=new StringBuilder(64);for(byte x:token)tokenHex.append(Character.forDigit((x>>>4)&15,16)).append(Character.forDigit(x&15,16));
          require(!ascii.contains(PairingEnvelope.HEADER)&&!ascii.contains("submitToken=")&&!ascii.contains(tokenHex.toString()),"plaintext pairing persisted");
      } finally {Arrays.fill(token,(byte)0);}
      require(!WalletLab.nativeValidateTestRecipient("nolgar1aaaaaaaaaaa".getBytes(StandardCharsets.US_ASCII)),"malformed native recipient accepted");
      require(LabVault.backupVerified(lab),"picker changed backup marker");
      runOnMainSync(()->{View b=findText(lab.getWindow().getDecorView(),"Choose private test pairing file",false);require(b!=null&&!b.isEnabled(),"replacement UI enabled");});
      require(!input.exists(),"raw shortcut appeared");
    }finally{Files.deleteIfExists(hash.toPath());}
}
