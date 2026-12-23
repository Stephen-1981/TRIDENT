"""Harden only the canonical private pilot after the legacy lab overlays run."""
from pathlib import Path

mobile = Path(__file__).resolve().parents[2] / "mobile-native"
panel = mobile / "RecoveryPanel.java"
tests = mobile / "WalletLabInstrumentation.java"
assert "org.lionshare.trident.walletpilot" in (mobile / "build.gradle").read_text()


def replace(text, before, after):
    assert text.count(before) == 1, before[:60]
    return text.replace(before, after)


def span(text, start, end, value):
    left = text.index(start)
    right = text.index(end, left)
    return replace(text, text[left:right], value)


s = panel.read_text()
# Reuse native clipboard controls from wallet-beta, with stricter consent,
# expiry and input validation in the owner build.
s = span(s, '        backup.addView(label("Copy the 18', '        consent=new CheckBox',
         '        backup.addView(label("Use only disposable test words. Copy uses the Android clipboard. Keyboards and clipboard history may keep a copy. Hide the words before pasting to verify.",14,MUTED));\n')
s = replace(s, "CLIP_MS=120000", "CLIP_MS=60000")
s = replace(s, "private String ownClipId;", "private static String ownClipId;")
s = replace(s, "private long clipExpires;", "private static long clipExpires;")
s = replace(s, "Test words copied. Save privately; clipboard is temporary.", "Test words copied. Keep TRIDENT open for automatic clearing in 60 seconds.")
s = replace(s, "if(metadata!=null&&ownClipId.equals", "if(description==null)return;\n            if(metadata!=null&&ownClipId.equals")
s = replace(s, "pasteWords.setEnabled(ready&&!revealed);", "pasteWords.setEnabled(ready&&!revealed&&consent.isChecked());")
s = span(s, "    private void pasteRecovery(){", "    private void updateControls()", '''
    static boolean pasteInto(Activity host,EditText field){
        if(!host.hasWindowFocus()||!field.isEnabled()||!field.isShown())return false;
        field.setText("");
        try{
            ClipboardManager manager=host.getSystemService(ClipboardManager.class);
            ClipData clip=manager==null?null:manager.getPrimaryClip();
            if(clip==null||clip.getItemCount()!=1||!clip.getDescription().hasMimeType("text/plain"))return false;
            ClipData.Item item=clip.getItemAt(0);
            CharSequence raw=item.getText();
            if(raw==null||raw.length()>256||item.getUri()!=null||item.getIntent()!=null)return false;
            String value=raw.toString().trim();
            if(!value.matches("[A-Za-z]+([ \\t\\r\\n]+[A-Za-z]+){17}"))return false;
            field.setText(value.replaceAll("[ \\t\\r\\n]+"," ").toLowerCase(java.util.Locale.ROOT));
            field.setSelection(field.length());return true;
        }catch(RuntimeException ignored){return false;}
    }
    private void pasteRecovery(){
        if(!ready()||!consent.isChecked()||phrase.getVisibility()==View.VISIBLE)return;
        clearExpiredClip();
        if(pasteInto(activity,entered))clearOwnClip();
        else Toast.makeText(activity,"Copy exactly 18 disposable test words first.",Toast.LENGTH_SHORT).show();
    }
''')
s = replace(s, "entered=new EditText(activity);", """entered=new EditText(activity){
            @Override public boolean onTextContextMenuItem(int id){return false;}
            @Override public boolean onDragEvent(android.view.DragEvent event){return false;}
        };
        entered.setLongClickable(false);
        entered.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if(android.os.Build.VERSION.SDK_INT>=29)
            backup.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        """)
s = replace(s, "if(hasFocus&&foreground)clearExpiredClip();", """
        if(hasFocus&&foreground){
            clearExpiredClip();
            if(ownClipId!=null)handler.postDelayed(this::clearExpiredClip,Math.max(0L,clipExpires-SystemClock.elapsedRealtime()));
        }
        if(!hasFocus){
            hideWords();
            entered.setText("");
            consent.setChecked(false);
        }
        updateControls();
    """)
s = replace(s, "return openWallet&&foreground", "return openWallet&&activity.hasWindowFocus()&&foreground")
s = replace(s, "if(foreground&&request==visibilityEpoch", "if(ready()&&request==visibilityEpoch")
s = replace(s, "if(!checked)hideWords();", 'if(!checked){hideWords();entered.setText("");}')
s = replace(s, "entered.setEnabled(ready&&!revealed);", "entered.setEnabled(ready&&!revealed&&consent.isChecked());")
s = replace(s, "verify.setEnabled(ready&&!revealed);", "verify.setEnabled(ready&&!revealed&&consent.isChecked());")
s = replace(s, "if(!ready()||phrase.getVisibility()==View.VISIBLE)", "if(!ready()||!consent.isChecked()||phrase.getVisibility()==View.VISIBLE)")
assert "android.content.extra.IS_SENSITIVE" in s and "clearOwnClip()" in s
panel.write_text(s)

# Keep the cross-package transfer entirely inside the disposable test driver.
# The separate fixture drives cross-package transfer without timing dependence.
t = tests.read_text()
t = replace(t, 'click(lab,"Copy test recovery words");assertCopied(lab,words);click(lab,"Hide words");',
'''runOnMainSync(()->{
                    ClipData clip=ClipData.newPlainText("Disposable TRIDENT test words",words);
                    PersistableBundle meta=new PersistableBundle();
                    meta.putBoolean("android.content.extra.IS_SENSITIVE",true);
                    meta.putString("org.lionshare.trident.clip-id",java.util.UUID.randomUUID().toString());
                    clip.getDescription().setExtras(meta);
                    clipboard(lab).setPrimaryClip(clip);
                });
                assertCopied(lab,words);click(lab,"Hide words");''')
t = span(t, '                stage="copy_1";', '            }else{\n                stage="reopen_verify";',
'''                stage="paper_reveal";
                assertClipboardCleared(lab);
                runOnMainSync(()->lab.onWindowFocusChanged(false));
                require(value(lab,"backup-words").isEmpty(),"words retained after focus loss");
                runOnMainSync(()->lab.onWindowFocusChanged(true));
                show(lab);require(words.equals(awaitWords(lab)),"reveal changed phrase");
                click(lab,"Hide words");
                stage="manual_negative";
                runOnMainSync(()->{
                    EditText field=lab.getWindow().getDecorView().findViewWithTag("backup-entry");
                    require(field.isEnabled()&&!field.isSaveEnabled()&&!field.isLongClickable(),"unsafe input");
                    require(!field.onTextContextMenuItem(android.R.id.paste),"paste enabled");
                    field.setText("zzzz "+words.substring(words.indexOf(' ')+1));
                });
                click(lab,"Verify test backup");
                await(lab,"backup-state","Test words did not match");
                require(!marker.exists(),"wrong phrase wrote success marker");
                stage="manual_positive";
                runOnMainSync(()->{
                    EditText field=lab.getWindow().getDecorView().findViewWithTag("backup-entry");
                    field.setText(words);
                });
                click(lab,"Verify test backup");
                await(lab,"backup-state","Backup verified on this device");
                require(marker.isFile()&&marker.length()==32,"backup marker missing");
                require(value(lab,"backup-entry").isEmpty(),"entry retained");
                assertClipboardCleared(lab);
                stage="clipboard_roundtrip";
                show(lab);require(words.equals(awaitWords(lab)),"unexpected phrase change");
                click(lab,"Copy test recovery words");assertCopied(lab,words);
                click(lab,"Hide words");click(lab,"Paste test recovery words");
                require(words.equals(value(lab,"backup-entry")),"paste mismatch");assertClipboardCleared(lab);
                click(lab,"Verify test backup");awaitEnabled(lab,"Verify test backup");
                stage="clipboard_replacement";
                show(lab);awaitWords(lab);click(lab,"Copy test recovery words");
                click(lab,"Hide words");replaceClipboard(lab,"unrelated note");
                click(lab,"Paste test recovery words");
                require(value(lab,"backup-entry").isEmpty(),"invalid clipboard accepted");
                replaceClipboard(lab,words);click(lab,"Paste test recovery words");
                require(words.equals(value(lab,"backup-entry")),"external paste failed");
                click(lab,"Verify test backup");awaitEnabled(lab,"Verify test backup");
                runOnMainSync(()->{
                    ClipData clip=clipboard(lab).getPrimaryClip();
                    require(clip!=null&&"Disposable external test note".contentEquals(clip.getDescription().getLabel()),"external clipboard replaced");
                    clipboard(lab).clearPrimaryClip();
                });
                result.putString("clipboard","TRIDENT_CONSENT_COPY_PASTE_CLEAR_AND_REPLACEMENT_OK");
                result.putString("paper_backup","TRIDENT_MANUAL_ENTRY_AND_FOCUS_REDACTION_OK");
''')
assert 'stage="clipboard_roundtrip"' in t
tests.write_text(t)
print("TRIDENT_OWNER_EXPLICIT_RECOVERY_CLIPBOARD")
