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
        restoreStart=restoreButton(column,"Restore test wallet",false);
        restoreStart.setEnabled(false);restoreStart.setVisibility(View.GONE);
        restoreStatus=label("",14,GOLD);restoreStatus.setTag("restore-status");
        restoreStatus.setVisibility(View.GONE);column.addView(restoreStatus);
        restoreBox=card(column);restoreBox.setVisibility(View.GONE);
        restoreBox.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if(android.os.Build.VERSION.SDK_INT>=29)
            restoreBox.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        restoreBox.addView(label("Restore offline",21,PALE));
        restoreBox.addView(label("Only use a disposable TRIDENT test wallet. Never enter a real recovery phrase. Restore recreates the address. Pairing and balance need separate verification.",14,MUTED));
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
        restoreBox.addView(restoreAddress);restoreBox.addView(restoreConsent);restoreBox.addView(restoreWords);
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
            restoreStart.setVisibility(View.GONE);restoreBox.setVisibility(View.VISIBLE);
        });
        restoreCancel.setOnClickListener(v->{
            if(restoring)return;
            forgetRestore();restoreBox.setVisibility(View.GONE);restoreStart.setVisibility(View.VISIBLE);
            restoreStatus.setText("Opening creates a new test wallet. If you already have one, restore it first.");restoreStatus.setVisibility(View.VISIBLE);walletEnabled(true);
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
                    if(blank){
                        restoreStatus.setText("Opening creates a new test wallet. If you already have one, restore it first.");
                        restoreStatus.setVisibility(View.VISIBLE);
                        restoreStart.setEnabled(true);restoreStart.setVisibility(View.VISIBLE);
                    }
                    walletEnabled(true);
                });
            }catch(Exception|LinkageError ignored){
                runOnUiThread(()->{
                    if(!isFinishing()&&!isDestroyed()){
                        restoreStatus.setText("Storage check unavailable. Reopen the app.");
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
                restoring=false;
                if(restored){
                    openedOrOpening=true;
                    restoreStatus.setText("Test wallet restored. Open it to check the address. Balance unverified.");
                    walletEnabled(true);
                }else if(retry){
                    restoreStatus.setText("Restore failed. Check the original test address and all 18 words.");
                    restoreStart.setVisibility(View.VISIBLE);walletEnabled(true);
                }else{
                    restoreStatus.setText("Restore stopped. Protected state exists or is unavailable. Keep this installation intact.");
                }
            });
        },"trident-offline-restore").start();
    }
