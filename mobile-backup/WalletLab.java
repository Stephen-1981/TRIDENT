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

/** Offline, owner-only disposable wallet backup rehearsal. Never import real words. */
public final class WalletLab extends Activity {
    private static native int nativeSelfTest();
    static native long nativeFingerprint(long a,long b,long c,int part);
    static native String nativeReceiveAddress(byte[] entropy);
    static native String nativeBackupPhrase(byte[] entropy);
    static native boolean nativeVerifyBackupPhrase(byte[] seed,byte[] entered);
    // Inherited native library symbols are not used by this offline preview.
    static native String nativeScanReceipt(byte[] entropy,byte[] blocks,byte[] checkpoint);
    static native boolean nativeVerifyTestSendInclusion(byte[] blocks,byte[] checkpoint,byte[] pending);
    static native String nativeBuildTestSend(byte[] entropy,byte[] blocks,byte[] checkpoint,byte[] recipient,byte[] tip,boolean consent);
    private static final int NAVY=0xff03111e,GOLD=0xffe8be73,PALE=0xffe3eaf0,MUTED=0xffa2b5c6,CARD=0xff0b2234,LINE=0xff254256;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private TextView state,address,phrase,backupState;
    private Button open,copy,show,hide,verify,copyWords,pasteWords;
    private EditText entered;
    private CheckBox consent;
    private boolean loaded,openWallet,foreground,busy;
    private long visibilityEpoch;
    private String ownClipId;
    private long clipExpires;
    private static final String CLIP_ID="org.lionshare.trident.clip-id";
    private static final long CLIP_MS=120000;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView label(String value,int size,int color){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(6),0,dp(6));return t;
    }
    private GradientDrawable shape(int fill,int border){
        GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(20));d.setStroke(dp(1),border);return d;
    }
    private LinearLayout card(LinearLayout parent){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(18),dp(14),dp(18),dp(14));box.setBackground(shape(CARD,LINE));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.topMargin=dp(14);parent.addView(box,params);return box;
    }
    private Button button(LinearLayout box,String text,boolean primary){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setMinHeight(dp(48));
        if(primary){b.setTextColor(NAVY);b.setBackgroundTintList(ColorStateList.valueOf(GOLD));}
        box.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;
    }
    @Override public void onCreate(Bundle ignored){
        super.onCreate(null);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(NAVY);getWindow().setNavigationBarColor(NAVY);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(NAVY);
        LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);column.setGravity(Gravity.TOP);column.setPadding(dp(20),dp(18),dp(20),dp(30));
        column.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        scroll.addView(column);setContentView(scroll);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon=new ImageView(this);icon.setImageResource(getResources().getIdentifier("trident","drawable",getPackageName()));
        icon.setContentDescription(null);header.addView(icon,new LinearLayout.LayoutParams(dp(54),dp(54)));
        LinearLayout head=new LinearLayout(this);head.setOrientation(LinearLayout.VERTICAL);head.setPadding(dp(12),0,0,0);
        TextView brand=label("TRIDENT",29,GOLD);brand.setTypeface(null,Typeface.BOLD);head.addView(brand);head.addView(label("NEPTUNE CASH  ·  YOUR VOYAGE",11,MUTED));header.addView(head);column.addView(header);
        column.addView(label("PRIVATE REGTEST PREVIEW  ·  OFFLINE",12,GOLD));
        LinearLayout home=card(column);
        home.addView(label("Your test wallet",24,PALE));
        state=label("Wallet locked",16,MUTED);state.setTag("wallet-state");home.addView(state);
        home.addView(label("— NPT  ·  no live balance",20,PALE));
        home.addView(label("No network connection or real funds. Never send mainnet NPT to this address.",13,MUTED));
        open=button(home,"Create or open test wallet",true);
        LinearLayout receive=card(column);receive.addView(label("Receive",22,PALE));
        address=label("",13,PALE);address.setTag("receive-address");address.setTypeface(Typeface.MONOSPACE);address.setSaveEnabled(false);receive.addView(address);
        copy=button(receive,"Copy test address",false);copy.setEnabled(false);
        copy.setOnClickListener(v->{if(openWallet){
            ClipboardManager manager=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if(manager!=null){manager.setPrimaryClip(ClipData.newPlainText("Test receiving address",address.getText()));Toast.makeText(this,"Test address copied",Toast.LENGTH_SHORT).show();}
        }});
        LinearLayout backup=card(column);backup.addView(label("Recovery rehearsal",22,PALE));
        backup.addView(label("Copy the 18 disposable test words to a private secure note, hide them, then paste them back to verify. Never enter a real recovery phrase. Do not share or screenshot the words.",14,MUTED));
        consent=new CheckBox(this);consent.setText("These are disposable test words only");consent.setTextColor(PALE);consent.setEnabled(false);consent.setSaveEnabled(false);backup.addView(consent);
        show=button(backup,"Show test recovery words",true);show.setEnabled(false);
        phrase=label("",17,GOLD);phrase.setTag("backup-words");phrase.setTextIsSelectable(false);phrase.setSaveEnabled(false);phrase.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        phrase.setVisibility(View.GONE);backup.addView(phrase);
        copyWords=button(backup,"Copy test recovery words",false);copyWords.setEnabled(false);copyWords.setVisibility(View.GONE);
        hide=button(backup,"Hide words",false);hide.setEnabled(false);hide.setVisibility(View.GONE);
        entered=new EditText(this);entered.setTag("backup-entry");entered.setHint("Paste or enter this wallet's 18 test words");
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
        try{System.loadLibrary("trident_android_jni");loaded=true;}catch(LinkageError e){state.setText("Wallet unavailable");open.setEnabled(false);}
        open.setOnClickListener(v->openLocal());
    }
    @Override protected void onResume(){super.onResume();foreground=true;clearExpiredClip();updateControls();}
    @Override protected void onPause(){foreground=false;hideWords();if(entered!=null)entered.setText("");if(consent!=null)consent.setChecked(false);super.onPause();}
    @Override protected void onDestroy(){hideWords();handler.removeCallbacksAndMessages(null);super.onDestroy();}
    @Override public void onWindowFocusChanged(boolean hasFocus){
        super.onWindowFocusChanged(hasFocus);
        if(hasFocus&&foreground)clearExpiredClip();
    }
    // Clipboard is an explicit, disposable-words-only convenience. Mark it
    // sensitive (Android 13+ suppresses preview), never monitor/read in background,
    // and only clear a clip that carries our current random identifier.
    private ClipboardManager clipboard(){return (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);}
    private void copyRecovery(){
        if(busy||!foreground||!openWallet||!consent.isChecked()||phrase.getVisibility()!=View.VISIBLE)return;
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
            Toast.makeText(this,"Test words copied. Save privately; clipboard is temporary.",Toast.LENGTH_LONG).show();
        }catch(RuntimeException ignored){Toast.makeText(this,"Copy unavailable",Toast.LENGTH_SHORT).show();}
    }
    private void clearExpiredClip(){if(ownClipId!=null&&SystemClock.elapsedRealtime()>=clipExpires)clearOwnClip();}
    private void clearOwnClip(){
        if(ownClipId==null||!foreground||!hasWindowFocus())return;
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
        if(busy||!foreground||!openWallet||phrase.getVisibility()==View.VISIBLE)return;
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
        if(open==null)return;
        boolean ready=loaded&&openWallet&&foreground&&!busy;
        open.setEnabled(loaded&&!busy);copy.setEnabled(ready);consent.setEnabled(ready);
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
    private void openLocal(){
        if(busy||!loaded)return;
        hideWords();entered.setText("");consent.setChecked(false);busy=true;openWallet=false;address.setText("");state.setText("Opening protected test wallet…");updateControls();
        new Thread(()->{
            String publicAddress="";boolean verified=false;
            try{LabVault.Opened opened=LabVault.check(this);publicAddress=opened.address;verified=LabVault.backupVerified(this);}catch(Exception|LinkageError ignored){}
            final String result=publicAddress;final boolean backup=verified;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                busy=false;openWallet=!result.isEmpty();
                address.setText(result);state.setText(openWallet?"Protected test wallet open":"Wallet unavailable");
                backupState.setText(backup?"Backup verified on this device":"Backup not yet rehearsed");
                open.setText(openWallet?"Reopen test wallet":"Create or open test wallet");updateControls();
            });
        },"trident-wallet-open").start();
    }
    private void reveal(){
        if(busy||!openWallet||!foreground||!consent.isChecked())return;
        entered.setText("");busy=true;updateControls();final long request=++visibilityEpoch;
        new Thread(()->{
            String words="";
            try{words=LabVault.backupPhrase(this);}catch(Exception|LinkageError ignored){}
            final String result=words;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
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
        if(busy||!openWallet||!foreground||phrase.getVisibility()==View.VISIBLE)return;
        // Lab-only normalization; this UI never sends text to the network or logs.
        String value=entered.getText().toString().trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+"," ");
        entered.setText("");
        if(!value.matches("[a-z]+( [a-z]+){17}")){backupState.setText("Test words did not match");return;}
        byte[] bytes=value.getBytes(StandardCharsets.US_ASCII);
        busy=true;updateControls();
        new Thread(()->{
            boolean ok=false;
            try{ok=LabVault.verifyBackup(this,bytes);}catch(Exception|LinkageError ignored){}finally{Arrays.fill(bytes,(byte)0);}
            final boolean verified=ok;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                busy=false;if(verified)clearOwnClip();backupState.setText(verified?"Backup verified on this device":"Test words did not match");updateControls();
            });
        },"trident-backup-verify").start();
    }
}
