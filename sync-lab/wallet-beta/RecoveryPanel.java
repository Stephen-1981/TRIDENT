package org.lionshare.trident.walletlab;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ClipDescription;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Same on-device backup rehearsal integrated with the private test wallet.
 * Only the current disposable vault may be verified. No phrase import. */
final class RecoveryPanel {
    private static final int NAVY=0xff03111e,GOLD=0xffe8be73,PALE=0xffe3eaf0,MUTED=0xffa2b5c6,CARD=0xff0b2234,LINE=0xff254256;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private TextView phrase,backupState;
    private Button show,hide,verify,copyWords,pasteWords;
    private EditText entered;
    private CheckBox consent;
    private boolean openWallet,foreground,busy;
    private final WalletLab activity;
    private final Button wallet;
    private long visibilityEpoch;
    private String ownClipId;
    private long clipExpires;
    private static final String CLIP_ID="org.lionshare.trident.clip-id";
    private static final long CLIP_MS=120000;
    private int dp(float v){return (int)(v*activity.getResources().getDisplayMetrics().density+0.5f);}
    private TextView label(String value,int size,int color){
        TextView t=new TextView(activity);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(6),0,dp(6));return t;
    }
    private Button button(LinearLayout box,String text,boolean primary){
        Button b=new Button(activity);b.setText(text);b.setAllCaps(false);b.setMinHeight(dp(48));
        if(primary){b.setTextColor(NAVY);b.setBackgroundTintList(ColorStateList.valueOf(GOLD));}
        box.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;
    }
    RecoveryPanel(WalletLab activity,LinearLayout backup,Button wallet){
        this.activity=activity;this.wallet=wallet;
        backup.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        backup.addView(label("Recovery rehearsal",22,PALE));
        backup.addView(label("Copy the 18 disposable test words to a private secure note, hide them, then paste them back to verify. Never enter a real recovery phrase. Do not share or screenshot the words.",14,MUTED));
        consent=new CheckBox(activity);consent.setText("These are disposable test words only");consent.setTextColor(PALE);consent.setEnabled(false);consent.setSaveEnabled(false);backup.addView(consent);
        show=button(backup,"Show test recovery words",true);show.setEnabled(false);
        phrase=label("",17,GOLD);phrase.setTag("backup-words");phrase.setTextIsSelectable(false);phrase.setSaveEnabled(false);phrase.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        phrase.setVisibility(View.GONE);backup.addView(phrase);
        copyWords=button(backup,"Copy test recovery words",false);copyWords.setEnabled(false);copyWords.setVisibility(View.GONE);
        hide=button(backup,"Hide words",false);hide.setEnabled(false);hide.setVisibility(View.GONE);
        entered=new EditText(activity);entered.setTag("backup-entry");entered.setHint("Paste or enter this wallet's 18 test words");
        entered.setTextColor(PALE);entered.setHintTextColor(MUTED);
        entered.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        entered.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_DONE);
        entered.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);entered.setSaveEnabled(false);entered.setEnabled(false);
        entered.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(256)});
        backup.addView(entered);
        pasteWords=button(backup,"Paste test recovery words",false);pasteWords.setEnabled(false);
        verify=button(backup,"Verify test backup",true);verify.setEnabled(false);
        backupState=label("Backup not yet rehearsed",14,MUTED);backupState.setTag("backup-state");backup.addView(backupState);
        consent.setOnCheckedChangeListener((b,checked)->{if(!checked)hideWords();updateControls();});
        show.setOnClickListener(v->reveal());hide.setOnClickListener(v->hideWords());verify.setOnClickListener(v->verifyWords());
        copyWords.setOnClickListener(v->copyRecovery());pasteWords.setOnClickListener(v->pasteRecovery());
        updateControls();
    }
    private boolean ready(){return openWallet&&foreground&&!busy&&wallet.isEnabled()&&activity.recoveryAllowed();}
    void refresh(){updateControls();}
    void opened(boolean ok,boolean verified){
        openWallet=ok;
        backupState.setText(verified&&ok?"Backup verified on this device":"Backup not yet rehearsed");
        updateControls();
    }
    void resumed(){foreground=true;clearExpiredClip();updateControls();}
    void paused(){foreground=false;hideWords();if(entered!=null)entered.setText("");if(consent!=null)consent.setChecked(false);}
    void destroyed(){foreground=false;hideWords();handler.removeCallbacksAndMessages(null);}
    void focus(boolean hasFocus){if(hasFocus&&foreground)clearExpiredClip();}
    // Never begin a node, pairing or wallet operation with a recovery thread in
    // flight. Clear any on-screen phrase and entry before external interactions.
    boolean beforeWalletAction(){
        if(busy)return false;
        hideWords();entered.setText("");consent.setChecked(false);clearOwnClip();
        return true;
    }
    // Clipboard is an explicit, disposable-words-only convenience. Mark it
    // sensitive (Android 13+ suppresses preview), never monitor/read in background,
    // and only clear a clip that carries our current random identifier.
    private ClipboardManager clipboard(){return (ClipboardManager)activity.getSystemService(Activity.CLIPBOARD_SERVICE);}
    private void copyRecovery(){
        if(!ready()||!consent.isChecked()||phrase.getVisibility()!=View.VISIBLE)return;
        String words=phrase.getText().toString();
        if(!words.matches("[a-z]+( [a-z]+){17}"))return;
        ClipboardManager manager=clipboard();if(manager==null)return;
        String id=java.util.UUID.randomUUID().toString();
        ClipData clip=ClipData.newPlainText("Disposable TRIDENT test words",words);
        PersistableBundle metadata=new PersistableBundle();
        metadata.putBoolean("android.content.extra.IS_SENSITIVE",true);
        metadata.putString(CLIP_ID,id);
        clip.getDescription().setExtras(metadata);
        try {
            manager.setPrimaryClip(clip);ownClipId=id;clipExpires=SystemClock.elapsedRealtime()+CLIP_MS;
            handler.postDelayed(()->{if(id.equals(ownClipId))clearExpiredClip();},CLIP_MS);
            Toast.makeText(activity,"Test words copied. Save privately; clipboard is temporary.",Toast.LENGTH_LONG).show();
        }catch(RuntimeException ignored){Toast.makeText(activity,"Copy unavailable",Toast.LENGTH_SHORT).show();}
    }
    private void clearExpiredClip(){if(ownClipId!=null&&SystemClock.elapsedRealtime()>=clipExpires)clearOwnClip();}
    private void clearOwnClip(){
        if(ownClipId==null||!foreground||!activity.hasWindowFocus())return;
        try{
            ClipboardManager manager=clipboard();if(manager==null)return;
            ClipDescription description=manager.getPrimaryClipDescription();
            PersistableBundle metadata=description==null?null:description.getExtras();
            if(metadata!=null&&ownClipId.equals(metadata.getString(CLIP_ID))){
                if(android.os.Build.VERSION.SDK_INT>=28)manager.clearPrimaryClip();
                else manager.setPrimaryClip(ClipData.newPlainText("Cleared",""));
            }
            ownClipId=null;clipExpires=0;
        }catch(RuntimeException ignored){}
    }
    private void pasteRecovery(){
        if(!ready()||phrase.getVisibility()==View.VISIBLE)return;
        try{
            ClipboardManager manager=clipboard();if(manager==null)return;
            ClipData clip=manager.getPrimaryClip();
            if(clip==null||clip.getItemCount()!=1||!clip.getDescription().hasMimeType("text/plain"))return;
            CharSequence text=clip.getItemAt(0).getText();
            if(text==null||text.length()>256){backupState.setText("Clipboard does not contain test words");return;}
            entered.setText(text);entered.setSelection(entered.length());
        }catch(RuntimeException ignored){backupState.setText("Paste unavailable");}
    }
    private void updateControls(){
        if(show==null)return;
        boolean ready=ready();
        consent.setEnabled(ready);
        boolean revealed=phrase.getVisibility()==View.VISIBLE;
        show.setEnabled(ready&&consent.isChecked()&&!revealed);
        hide.setEnabled(ready&&revealed);copyWords.setEnabled(ready&&revealed&&consent.isChecked());entered.setEnabled(ready&&!revealed);
        pasteWords.setEnabled(ready&&!revealed);
        verify.setEnabled(ready&&!revealed);
    }
    private void hideWords(){
        visibilityEpoch++;
        if(phrase!=null){phrase.setText("");phrase.setVisibility(View.GONE);}
        if(hide!=null)hide.setVisibility(View.GONE);
        if(copyWords!=null)copyWords.setVisibility(View.GONE);
        updateControls();
    }
    private void reveal(){
        if(!ready()||!consent.isChecked())return;
        entered.setText("");busy=true;updateControls();final long request=++visibilityEpoch;
        new Thread(()->{
            String words="";
            try{words=LabVault.backupPhrase(activity);}catch(Exception|LinkageError ignored){}
            final String result=words;
            activity.runOnUiThread(()->{
                if(activity.isDestroyed()||activity.isFinishing())return;
                busy=false;
                if(foreground&&request==visibilityEpoch&&consent.isChecked()&&!result.isEmpty()){
                    phrase.setText(result);phrase.setVisibility(View.VISIBLE);hide.setVisibility(View.VISIBLE);copyWords.setVisibility(View.VISIBLE);
                    handler.postDelayed(()->{if(request==visibilityEpoch)hideWords();},60000);
                }
                updateControls();
            });
        },"trident-backup-display").start();
    }
    private void verifyWords(){
        if(!ready()||phrase.getVisibility()==View.VISIBLE)return;
        // Lab-only normalization; this UI never sends text to the network or logs.
        String value=entered.getText().toString().trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+"," ");
        entered.setText("");
        if(!value.matches("[a-z]+( [a-z]+){17}")){backupState.setText("Test words did not match");return;}
        byte[] bytes=value.getBytes(StandardCharsets.US_ASCII);
        busy=true;updateControls();
        new Thread(()->{
            boolean ok=false;
            try{ok=LabVault.verifyBackup(activity,bytes);}catch(Exception|LinkageError ignored){}finally{Arrays.fill(bytes,(byte)0);}
            final boolean verified=ok;
            activity.runOnUiThread(()->{
                if(activity.isDestroyed()||activity.isFinishing())return;
                busy=false;if(verified)clearOwnClip();backupState.setText(verified?"Backup verified on this device":"Test words did not match");updateControls();
            });
        },"trident-backup-verify").start();
    }
}
