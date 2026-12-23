    private void backupFlow(Activity lab,File record,Bundle result)throws Exception{
        File marker=new File(record.getParentFile(),LabVault.BACKUP_MARKER);
        byte[] before=Files.readAllBytes(record.toPath());
        awaitFocus(lab);
        require(value(lab,"backup-words").isEmpty()&&value(lab,"backup-entry").isEmpty(),"backup text visible on startup");
        if("create".equals(phaseName)){
            stage="initial_reveal";
            require(!marker.exists(),"unexpected backup marker");
            click(lab,"Copy test address");
            runOnMainSync(()->{
                ClipData clip=clipboard(lab).getPrimaryClip();
                TextView address=lab.getWindow().getDecorView().findViewWithTag("regtest-receive-address");
                require(clip!=null&&clip.getItemCount()==1&&address.getText().toString().contentEquals(clip.getItemAt(0).getText()),"address clipboard mismatch");
                clipboard(lab).clearPrimaryClip();
            });
                show(lab);
                String words=awaitWords(lab);
                stage="copy_1";click(lab,"Copy test recovery words");assertCopied(lab,words);
                click(lab,"Hide words");require(value(lab,"backup-words").isEmpty(),"hide failed");
                stage="negative_paste";replaceClipboard(lab,"zzzz "+words.substring(words.indexOf(' ')+1));
                click(lab,"Paste test recovery words");
                require(value(lab,"backup-entry").startsWith("zzzz "),"paste wrong words failed");
                click(lab,"Verify test backup");
                stage="negative_verify";await(lab,"backup-state","Test words did not match");
                require(!marker.exists(),"wrong phrase wrote success marker");
                show(lab);require(words.equals(awaitWords(lab)),"reveal changed phrase");
                stage="copy_2";click(lab,"Copy test recovery words");assertCopied(lab,words);
                click(lab,"Hide words");
                click(lab,"Paste test recovery words");
                stage="positive_paste";require(words.equals(value(lab,"backup-entry")),"paste changed words");
                click(lab,"Verify test backup");
                await(lab,"backup-state","Backup verified on this device");
                require(marker.isFile()&&marker.length()==32,"backup marker missing");
                require(value(lab,"backup-entry").isEmpty(),"entry retained");
                stage="clipboard_clear";assertClipboardCleared(lab);
                // Simulate copying the saved private note back from another app.
                show(lab);require(words.equals(awaitWords(lab)),"reveal changed phrase");
                stage="copy_3";click(lab,"Copy test recovery words");assertCopied(lab,words);
                click(lab,"Hide words");
                stage="external_note_paste";replaceClipboard(lab,words);
                click(lab,"Paste test recovery words");
                require(words.equals(value(lab,"backup-entry")),"saved note paste failed");
                click(lab,"Verify test backup");
                stage="external_note_verify";awaitEnabled(lab,"Verify test backup");
                await(lab,"backup-state","Backup verified on this device");
                runOnMainSync(()->{
                    ClipData clip=clipboard(lab).getPrimaryClip();
                    require(clip!=null&&clip.getDescription().getLabel().toString().equals("Disposable external test note"),"unrelated clipboard cleared");
                    clipboard(lab).clearPrimaryClip();
                });
                words="";
                result.putString("copy_paste","TRIDENT_ANDROID_SENSITIVE_COPY_PASTE_VERIFIED");
            }else{
                stage="reopen_verify";require(LabVault.backupVerified(lab),"backup marker missing on same vault");
                await(lab,"backup-state","Backup verified on this device");
                show(lab);awaitWords(lab);
                runOnMainSync(()->lab.moveTaskToBack(true));
                await(lab,"backup-words","");
                require(value(lab,"backup-entry").isEmpty(),"entry remained after pause");
            }
        require(Arrays.equals(before,Files.readAllBytes(record.toPath())),"protected record changed");
        require(LabVault.backupVerified(lab),"backup marker not bound to protected vault");
        require(value(lab,"backup-words").isEmpty()&&value(lab,"backup-entry").isEmpty(),"backup text retained");
        result.putString("backup_result","TRIDENT_ANDROID_BACKUP_REHEARSAL_PHASE_OK");
    }
