    // A CheckBox with only an OnCheckedChangeListener can toggle while
    // performClick() returns false. Assert the actual state and action gate.
    private void confirmRestoreConsent(Activity lab){
        AtomicReference<Boolean> consent=new AtomicReference<>(false);
        runOnMainSync(()->{
            View root=lab.getWindow().getDecorView();
            View v=text(root,"I am restoring a disposable regtest wallet");
            if(!(v instanceof CheckBox)||!v.isEnabled())return;
            CheckBox box=(CheckBox)v;
            if(box.isChecked())return;
            box.performClick();
            consent.set(box.isChecked()&&text(root,"Verify and restore").isEnabled());
        });
        require(consent.get(),"restore consent did not enable verification");
    }
    private void restoreRequireEmpty(Activity lab)throws Exception {
        require(LabVault.restorationAvailable(lab),"target protected state not empty");
    }
    private void restoreExpectReject(Activity lab,byte[] words,boolean consent)throws Exception {
        boolean reject=false;try{LabVault.restoreFixture(lab,words,consent);}catch(Exception e){reject=true;}
        require(reject,"invalid restore accepted");restoreRequireEmpty(lab);
    }
    // Only clear this CI source clip, never an unrelated current clip. The
    // cleanup fallback is allowed to match metadata/label in disposable emulator.
    private void clearRestoreClip(Activity lab,String expectedId){
        runOnMainSync(()->{
            try{
                ClipData current=clipboard(lab).getPrimaryClip();
                if(current==null||!"Disposable TRIDENT test words".contentEquals(current.getDescription().getLabel()))return;
                PersistableBundle meta=current.getDescription().getExtras();
                String id=meta==null?null:meta.getString("org.lionshare.trident.clip-id");
                if(meta!=null&&meta.getBoolean("android.content.extra.IS_SENSITIVE")&&id!=null&&(expectedId==null||expectedId.equals(id)))clipboard(lab).clearPrimaryClip();
            }catch(RuntimeException ignored){}
        });
    }
    private void restoreTarget(Bundle result)throws Exception{
        require("org.lionshare.trident.walletrestoretarget".equals(getTargetContext().getPackageName()),"wrong restoration package");
        Activity lab=startActivitySync(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(getTargetContext().getPackageName(),"org.lionshare.trident.walletlab.WalletLab").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        waitForIdleSync();awaitFocus(lab);
        require((lab.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0,"restore window insecure");
        if("fresh_restore_cleanup".equals(phaseName)){
            clearRestoreClip(lab,null);runOnMainSync(lab::finish);return;
        }
        File dir=lab.getNoBackupFilesDir(),record=new File(dir,LabVault.FILE);
        String expected=new String(Files.readAllBytes(new File(dir,"ci-restore-address.txt").toPath()),StandardCharsets.US_ASCII);
        if("fresh_restore".equals(phaseName)){
            pairStage="restore_target_empty";restoreRequireEmpty(lab);
            pairStage="restore_native_cancel";
            awaitEnabled(lab,"Restore test wallet");click(lab,"Restore test wallet");
            runOnMainSync(()->{
                View root=lab.getWindow().getDecorView();
                require(!text(root,"Verify and restore").isEnabled()&&!text(root,"Open test wallet").isEnabled(),"create or consent gate");
                ((EditText)root.findViewWithTag("restore-address")).setText(expected);
            });
            click(lab,"Cancel restore");
            require(value(lab,"restore-address").isEmpty(),"cancel retained address");
            restoreRequireEmpty(lab);
            pairStage="restore_read_disposable_fixture";
            AtomicReference<byte[]> words=new AtomicReference<>();AtomicReference<String> clipId=new AtomicReference<>();
            runOnMainSync(()->{
                ClipData clip=clipboard(lab).getPrimaryClip();
                require(clip!=null&&clip.getItemCount()==1&&"Disposable TRIDENT test words".contentEquals(clip.getDescription().getLabel()),"source clip unavailable");
                PersistableBundle meta=clip.getDescription().getExtras();
                require(meta!=null&&meta.getBoolean("android.content.extra.IS_SENSITIVE")&&meta.getString("org.lionshare.trident.clip-id")!=null,"source sensitive clip marker missing");
                CharSequence value=clip.getItemAt(0).getText();require(value!=null&&value.length()<=256,"source clip invalid");
                words.set(value.toString().getBytes(StandardCharsets.US_ASCII));clipId.set(meta.getString("org.lionshare.trident.clip-id"));
            });
            byte[] actual=words.getAndSet(null);require(actual!=null&&actual.length>0,"source seed unavailable");
            try {
                pairStage="restore_no_consent";restoreExpectReject(lab,actual.clone(),false);
                pairStage="restore_malformed";restoreExpectReject(lab,new byte[]{1},true);
                pairStage="restore_wrong_valid";byte[] other=new byte[24];other[0]=1;String wrong=WalletLab.nativeBackupPhrase(other);Arrays.fill(other,(byte)0);
                require(wrong.matches("[a-z]+( [a-z]+){17}")&&!Arrays.equals(wrong.getBytes(StandardCharsets.US_ASCII),actual),"independent wrong phrase missing");
                restoreExpectReject(lab,wrong.getBytes(StandardCharsets.US_ASCII),true);
                pairStage="restore_partial";
                File interrupted=new File(dir,LabVault.FILE+".new");
                require(interrupted.createNewFile(),"partial fixture unavailable");
                try{require(!LabVault.restorationAvailable(lab),"partial vault allowed");}
                finally{require(interrupted.delete(),"partial fixture cleanup");}
                pairStage="restore_native_negative";
                click(lab,"Restore test wallet");
                confirmRestoreConsent(lab);
                runOnMainSync(()->{
                    View root=lab.getWindow().getDecorView();
                    ((EditText)root.findViewWithTag("restore-address")).setText(expected);
                    ((EditText)root.findViewWithTag("restore-input")).setText(wrong);
                    lab.onWindowFocusChanged(false);
                    require(!text(root,"Verify and restore").isEnabled(),"consent retained after focus loss");
                    lab.onWindowFocusChanged(true);
                });
                require(value(lab,"restore-input").isEmpty()&&value(lab,"restore-address").isEmpty(),"focus retained input");
                confirmRestoreConsent(lab);
                runOnMainSync(()->{
                    View root=lab.getWindow().getDecorView();
                    ((EditText)root.findViewWithTag("restore-address")).setText(expected);
                    ((EditText)root.findViewWithTag("restore-input")).setText(wrong);
                });
                pairStage="restore_reject_wrong_words";
                click(lab,"Verify and restore");
                await(lab,"restore-status","Restore failed. Check the original test address and all 18 words.");
                restoreRequireEmpty(lab);
                pairStage="restore_native_commit";
                click(lab,"Restore test wallet");confirmRestoreConsent(lab);
                runOnMainSync(()->{
                    View root=lab.getWindow().getDecorView();
                    ((EditText)root.findViewWithTag("restore-address")).setText(expected);
                });
                click(lab,"Paste recovery words");
                require(Arrays.equals(actual,value(lab,"restore-input").getBytes(StandardCharsets.US_ASCII)),"restore paste failed");
                click(lab,"Verify and restore");
                await(lab,"restore-status","Test wallet restored. Open it to check the address. Balance unverified.");
                require(value(lab,"restore-input").isEmpty()&&value(lab,"restore-address").isEmpty(),"commit retained input");
                result.putString("restore_ui","TRIDENT_NATIVE_CANCEL_FOCUS_PARTIAL_MISMATCH_RESTORE_OK");
                require(record.isFile()&&record.length()==72&&expected.equals(LabVault.verifyRestoreFixture(lab)),"fresh target restore mismatch");
                byte[] before=Files.readAllBytes(record.toPath());boolean rejected=false;
                try{LabVault.restoreFixture(lab,actual.clone(),true);}catch(Exception e){rejected=true;}
                require(rejected&&Arrays.equals(before,Files.readAllBytes(record.toPath())),"existing vault overwritten");
                runOnMainSync(()->{ClipData current=clipboard(lab).getPrimaryClip();PersistableBundle meta=current==null?null:current.getDescription().getExtras();
                    require(meta!=null&&clipId.get().equals(meta.getString("org.lionshare.trident.clip-id")),"source clip changed");clipboard(lab).clearPrimaryClip();});
                assertClipboardCleared(lab);
            }finally{Arrays.fill(actual,(byte)0);clearRestoreClip(lab,clipId.get());}
        }else{
            pairStage="restore_reopen";require(record.isFile()&&record.length()==72&&!LabVault.restorationAvailable(lab),"restored record unavailable");
            byte[] before=Files.readAllBytes(record.toPath());
            LabVault.Opened opened=LabVault.check(lab);
            require(expected.equals(opened.address)&&opened.receipt.isEmpty()&&!opened.pending&&expected.equals(LabVault.verifyRestoreFixture(lab)),"reopen or offline-only scan mismatch");
            require(Arrays.equals(before,Files.readAllBytes(record.toPath())),"reopen changed encrypted vault");
        }
        require(!EnrollmentStore.locked(lab)&&!new File(dir,SyncStore.RECORD).exists()&&!new File(dir,SyncStore.PLAN).exists()&&!new File(dir,SyncStore.ATTEMPT).exists()&&!new File(dir,"ci-public-send.json").exists(),"offline restore modified sync state");
        result.putString("restore_result","TRIDENT_FRESH_VAULT_ADDRESS_SNAPSHOTS_AND_EXACT_SPEND_OK");
        result.putString("storage_phase",phaseName);
        runOnMainSync(lab::finish);
    }
