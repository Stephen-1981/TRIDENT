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
s = span(s, "import android.content.ClipData;", "import android.content.res.ColorStateList;", "")
s = span(s, "    private String ownClipId;", "    private int dp(", "")
s = span(s, "    // Clipboard is an explicit", "    private void updateControls()", "")
s = span(s, '        backup.addView(label("Copy the 18', '        consent=new CheckBox',
         '        backup.addView(label("Write the 18 disposable words on paper in order. Hide them, then enter them here. Use only this test wallet. Never enter real recovery words.",14,MUTED));\n')
for line in ("copyWords=button(", "pasteWords=button(", "copyWords.setOnClickListener(",
             "pasteWords.setEnabled(", "if(copyWords!=null)"):
    s = span(s, "        " + line, "\n", "")
for old in (",copyWords,pasteWords", "copyWords.setEnabled(ready&&revealed&&consent.isChecked());",
            "copyWords.setVisibility(View.VISIBLE);", "if(verified)clearOwnClip();", "clearOwnClip();",
            "clearExpiredClip();updateControls();"):
    s = replace(s, old, "updateControls();" if old.startswith("clearExpired") else "")
s = replace(s, "Paste or enter", "Enter")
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
assert all(word not in s for word in ("Clipboard", "ClipData", "copyWords", "pasteWords", "clearOwnClip"))
panel.write_text(s)

# Keep the cross-package transfer entirely inside the disposable test driver.
# The owner app has no recovery clipboard API, even during the emulator run.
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
                result.putString("paper_backup","TRIDENT_MANUAL_ENTRY_AND_FOCUS_REDACTION_OK");
''')
assert '"Copy test recovery words"' not in t and '"Paste test recovery words"' not in t
tests.write_text(t)
print("TRIDENT_OWNER_RECOVERY_CLIPBOARD_CONTROLS_REMOVED")
