    // Native only. No WebView, saved view state, file import or wallet-network calls.
    private Button restoreStart,restoreSubmit,restoreCancel;
    private LinearLayout restoreBox;
    private TextView restoreStatus;
    private EditText restoreAddress,restoreWords;
    private CheckBox restoreConsent;
    private boolean restoring,openedOrOpening;

    private Button restoreButton(LinearLayout parent,String caption,boolean primary){
        Button b=new Button(this);b.setText(caption);b.setAllCaps(false);
        b.setFilterTouchesWhenObscured(true);b.setMinHeight(dp(48));
        parent.addView(b,new LinearLayout.LayoutParams(-1,-2));
        PilotNativeStyle.button(b,primary);return b;
    }
    private void installRestore(LinearLayout column){
        restoreStart=restoreButton(column,"Restore wallet",false);
        restoreStart.setEnabled(false);restoreStart.setVisibility(View.GONE);
        restoreStatus=label("",14,GOLD);restoreStatus.setTag("restore-status");
        restoreStatus.setVisibility(View.GONE);column.addView(restoreStatus);
        restoreBox=card(column);restoreBox.setVisibility(View.GONE);
        restoreBox.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if(android.os.Build.VERSION.SDK_INT>=29)
            restoreBox.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        restoreBox.addView(label("Restore wallet offline",21,PALE));
        restoreBox.addView(label("Never enter a real recovery phrase. This pilot checks your 18 words against your original test address. Your balance needs a separate check.",14,MUTED));
        restoreAddress=new EditText(this);restoreAddress.setHint("Original test receive address");
        restoreAddress.setMaxLines(2);restoreAddress.setTag("restore-address");
        restoreAddress.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        restoreConsent=new CheckBox(this);restoreConsent.setText("I am restoring a disposable regtest wallet");
        restoreConsent.setSaveEnabled(false);restoreConsent.setFilterTouchesWhenObscured(true);
        PilotNativeStyle.check(restoreConsent);
        restoreWords=new EditText(this){
            @Override public boolean onTextContextMenuItem(int id){return false;}
            @Override public boolean onDragEvent(android.view.DragEvent event){return false;}
        };
        restoreWords.setHint("18 lowercase words, single spaces");restoreWords.setTag("restore-input");
        restoreWords.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        restoreWords.setLongClickable(false);restoreWords.setEnabled(false);
        restoreWords.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        for(EditText field:new EditText[]{restoreAddress,restoreWords}){
            field.setSaveEnabled(false);field.setFilterTouchesWhenObscured(true);
            field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
            field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(field==restoreWords?257:4097)});
            field.setTextColor(PALE);field.setHintTextColor(MUTED);PilotNativeStyle.field(field);
        }
        restoreBox.addView(label("Original test address",15,PALE));restoreBox.addView(restoreAddress);restoreBox.addView(restoreConsent);restoreBox.addView(label("18 recovery words",15,PALE));restoreBox.addView(restoreWords);
        Button pasteRestore=restoreButton(restoreBox,"Paste recovery words",false);
        pasteRestore.setEnabled(false);
        pasteRestore.setOnClickListener(v->{
            if(restoring||!restoreConsent.isChecked()||restoreBox.getVisibility()!=View.VISIBLE)return;
            if(!RecoveryPanel.pasteInto(this,restoreWords))
                Toast.makeText(this,"Copy exactly 18 disposable test words first.",Toast.LENGTH_SHORT).show();
        });
        restoreSubmit=restoreButton(restoreBox,"Verify and restore",true);restoreSubmit.setEnabled(false);
        restoreCancel=restoreButton(restoreBox,"Cancel restore",false);
        restoreConsent.setOnCheckedChangeListener((v,checked)->{
            if(!checked)restoreWords.setText("");
            pasteRestore.setEnabled(checked&&!restoring);restoreWords.setEnabled(checked&&!restoring);restoreSubmit.setEnabled(checked&&!restoring);
        });
        restoreStart.setOnClickListener(v->{
            if(!loaded||!run.isEnabled()||!hasWindowFocus()||openedOrOpening||!recoveryAllowed()||!beforeWalletAction())return;
            walletEnabled(false);restoreStatus.setVisibility(View.GONE);
            welcome.setVisibility(View.GONE);run.setVisibility(View.GONE);
            restoreStart.setVisibility(View.GONE);restoreBox.setVisibility(View.VISIBLE);
        });
        restoreCancel.setOnClickListener(v->{
            if(restoring)return;
            forgetRestore();restoreBox.setVisibility(View.GONE);
            welcome.setVisibility(View.VISIBLE);chooseWallet(true);
        });
        restoreSubmit.setOnClickListener(v->commitRestore());
    }
    private void offerRestore(){
        walletEnabled(false);
        new Thread(()->{
            try{
                boolean blank=LabVault.restorationAvailable(this);
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed()||openedOrOpening)return;
                    chooseWallet(blank);
                });
            }catch(Exception|LinkageError ignored){
                runOnUiThread(()->{
                    if(!isFinishing()&&!isDestroyed()){
                        welcomeDetail.setText("Wallet unavailable");run.setVisibility(View.GONE);restoreStatus.setText("Storage check unavailable. Reopen the app.");
                        restoreStatus.setVisibility(View.VISIBLE);
                    }
                });
            }
        },"trident-restore-check").start();
    }
    private void forgetRestore(){
        if(restoreBox==null)return;
        restoreWords.setText("");restoreConsent.setChecked(false);restoreAddress.setText("");
    }
    private void commitRestore(){
        if(restoring||openedOrOpening||!hasWindowFocus()||!restoreConsent.isChecked()
            ||restoreBox.getVisibility()!=View.VISIBLE||!recoveryAllowed())return;
        String expected=restoreAddress.getText().toString().trim();
        CharSequence input=restoreWords.getText();
        byte[] words=new byte[input.length()<=256?input.length():0];
        for(int i=0;i<words.length;i++){
            char ch=input.charAt(i);words[i]=(byte)(ch<128?ch:0);
        }
        restoring=true;forgetRestore();restoreBox.setVisibility(View.GONE);
        restoreStatus.setText("Verifying locally…");restoreStatus.setVisibility(View.VISIBLE);
        new Thread(()->{
            boolean success=false,empty=false;
            try{
                if(nativeSelfTest()!=1)throw new IllegalStateException();
                LabVault.restorePaper(this,words,expected,true);success=true;
            }catch(Exception|LinkageError ignored){
                try{empty=LabVault.restorationAvailable(this);}catch(Exception|LinkageError unavailable){}
            }finally{java.util.Arrays.fill(words,(byte)0);}
            final boolean restored=success,retry=empty;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                restoring=false;welcome.setVisibility(View.VISIBLE);
                if(restored){
                    openedOrOpening=true;
                    restoreStatus.setText("Test wallet restored. Open it to check the address. Balance unverified.");
                    chooseWallet(false);
                }else if(retry){
                    restoreStatus.setText("Restore failed. Check the original test address and all 18 words.");
                    chooseWallet(true);
                }else{
                    welcomeDetail.setText("Wallet unavailable");restoreStatus.setText("Restore stopped. Protected state exists or is unavailable. Keep this installation intact.");
                }
            });
        },"trident-offline-restore").start();
    }
    private TextView welcomeTitle,welcomeDetail;
    private LinearLayout welcome;
    private Button backupShortcut;
    private View[] walletViews;
    private boolean creating;

    private void welcomeScreen(LinearLayout column){
        welcome=card(column);
        welcome.addView(label("PRIVATE TEST · NO REAL FUNDS",12,GOLD));
        welcomeTitle=label("Your wallet",30,PALE);
        welcomeTitle.setTypeface(Typeface.create("serif",Typeface.NORMAL));
        welcome.addView(welcomeTitle);
        welcomeDetail=label("Checking this device…",16,MUTED);
        welcome.addView(welcomeDetail);
        walletMenu=card(column);
        walletMenu.setVisibility(View.GONE);
        walletMenu.addView(label("TEST WALLET · NO REAL FUNDS",12,GOLD));
        walletTitle=label("",27,PALE);
        walletTitle.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        walletMenu.addView(walletTitle);
        walletNote=label("",15,MUTED);walletMenu.addView(walletNote);
        backupShortcut=restoreButton(walletMenu,"Back up wallet",true);
        backupShortcut.setOnClickListener(v->showWalletPage("recovery"));
        restoreButton(walletMenu,"Receive",false).setOnClickListener(v->showWalletPage("receive"));
        paymentShortcut=restoreButton(walletMenu,"Review test payment",false);
        paymentShortcut.setOnClickListener(v->showWalletPage("send"));
        paymentNote=label("",14,MUTED);walletMenu.addView(paymentNote);
        restoreButton(walletMenu,"Developer tools",false).setOnClickListener(v->showWalletPage("pair"));
        pageHeader=card(column);pageHeader.setVisibility(View.GONE);
        restoreButton(pageHeader,"Back to wallet",false).setOnClickListener(v->showWalletPage(null));
        pageHelp=label("",15,MUTED);pageHeader.addView(pageHelp);
        backupAddress=restoreButton(pageHeader,"Copy address for backup",false);
        backupAddress.setOnClickListener(v->copyAddress.performClick());
    }
    private LinearLayout walletMenu,pageHeader;
    private TextView walletTitle,walletNote,paymentNote,pageHelp;
    private Button paymentShortcut,backupAddress;
    private View diagnostics;
    private boolean paymentReady;
    private void showWalletPage(String page){
        if(!run.isEnabled()||!beforeWalletAction())return;
        boolean home=page==null;
        backupAddress.setVisibility("recovery".equals(page)?View.VISIBLE:View.GONE);
        if(home&&paymentReady&&!disclosure.isEnabled()&&!submitButton.isEnabled()){
            paymentReady=false;paymentShortcut.setVisibility(View.GONE);paymentNote.setText(sendStatus.getText());
        }
        walletMenu.setVisibility(home?View.VISIBLE:View.GONE);
        pageHeader.setVisibility(home?View.GONE:View.VISIBLE);
        for(View view:walletViews)view.setVisibility(View.GONE);
        if("receive".equals(page)){
            pageHelp.setText("Copy your full test address. Keep it for recovery. Never send real NPT here.");
            pilotReceive.setVisibility(View.VISIBLE);
        }else if("recovery".equals(page)){
            pageHelp.setText("Save your full test address before revealing your words. Then write down your 18 test words in order. Screenshots are blocked for privacy.");
            pilotRecovery.setVisibility(View.VISIBLE);
        }else if("pair".equals(page)){
            pageHelp.setText("Developer tools · Optional. Only testers with a pairing file and separate fingerprint can connect to a private test node. The file button opens Android Files. Never select your recovery words.");
            pilotPair.setVisibility(View.VISIBLE);
            diagnostics.setVisibility(View.VISIBLE);
        }else if("send".equals(page)){
            pageHelp.setText(paymentReady?"Isolated test payment only. Check the recipient, amount and fee before confirming.":paymentNote.getText());
            if(paymentReady)pilotSend.setVisibility(View.VISIBLE);
        }
        pilotScroll.post(()->pilotScroll.scrollTo(0,0));
    }
    private void chooseWallet(boolean blank){
        creating=blank;
        welcomeTitle.setText(blank?"Set up your wallet":"Welcome back");
        welcomeDetail.setText(blank?"Create a new test wallet on this phone or restore one you already have.":"Open the test wallet saved on this phone.");
        run.setText(blank?"Create wallet":"Open wallet");
        run.setVisibility(View.VISIBLE);
        restoreStart.setVisibility(blank?View.VISIBLE:View.GONE);
        restoreStart.setEnabled(blank);
        walletEnabled(true);
    }
    private void finishSetup(boolean opened,boolean backedUp,boolean paymentPending,boolean verified){
        if(!opened){
            run.setVisibility(View.GONE);
            welcomeTitle.setText("Wallet unavailable");
            welcomeDetail.setText("Close and reopen TRIDENT. Keep your app data intact.");
            return;
        }
        walletTitle.setText(creating?"Wallet created":"Wallet open");
        creating=false;
        welcome.setVisibility(View.GONE);
        run.setVisibility(View.GONE);
        if(backedUp)backupComplete();
        else walletNote.setText("Saved on this phone. Back up your address and 18 words so you can restore this test wallet.");
        paymentReady=disclosure.isEnabled()||submitButton.isEnabled();
        paymentShortcut.setVisibility(paymentReady?View.VISIBLE:View.GONE);
        paymentNote.setText(paymentReady?"A test payment is ready for review.":paymentPending?sendStatus.getText():"Offline · Sending needs a verified test payment. No connection is needed for backup.");
        if(verified)walletMenu.addView(label(receiptValue.getText().toString(),18,GOLD),2);
        String target=pilotSection;pilotSection=null;
        showWalletPage(target);
    }
    void backupComplete(){
        walletNote.setText("Backup verified on this phone. Keep your test words and original address safe.");
        backupShortcut.setText("Manage backup");
    }
