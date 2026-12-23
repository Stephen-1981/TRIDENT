package org.lionshare.trident.walletlab;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.InputStream;
import java.util.Arrays;

/** Explicit private regtest pairing. The document picker is local-only. Raw
 * pairing bytes exist only during preview, never in clipboard or saved state. */
final class EnrollmentPanel {
    static final int PICK=4173;
    private final Activity activity;
    private final Button wallet,choose,confirm,cancel;
    private final TextView status,preview;
    private final EditText fingerprint;
    private byte[] pending;
    private boolean foreground,busy,ready;
    private long epoch;
    EnrollmentPanel(Activity a,LinearLayout box,Button w){
        activity=a;wallet=w;
        TextView title=new TextView(a);title.setText("Connect private test node");title.setTextColor(0xffe8be73);title.setTextSize(20);box.addView(title);
        status=new TextView(a);status.setTextColor(0xffe3eaf0);status.setTag("pair-status");box.addView(status);
        choose=new Button(a);choose.setText("Choose private test pairing file");choose.setAllCaps(false);box.addView(choose);
        preview=new TextView(a);preview.setTextColor(0xffe3eaf0);preview.setTag("pair-preview");box.addView(preview);
        fingerprint=new EditText(a);fingerprint.setTag("pair-fingerprint");fingerprint.setHint("Fingerprint from your trusted node");fingerprint.setHintTextColor(0xffa2b5c6);
        fingerprint.setTextColor(0xffe3eaf0);fingerprint.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        fingerprint.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);fingerprint.setFilters(new InputFilter[]{new InputFilter.LengthFilter(64)});
        fingerprint.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);fingerprint.setSaveEnabled(false);box.addView(fingerprint);
        confirm=new Button(a);confirm.setText("Confirm private test pairing");confirm.setAllCaps(false);box.addView(confirm);
        cancel=new Button(a);cancel.setText("Cancel pairing");cancel.setAllCaps(false);box.addView(cancel);
        choose.setOnClickListener(v->choose());confirm.setOnClickListener(v->confirm());cancel.setOnClickListener(v->{clear();status.setText("Pairing cancelled");refresh();});
        clear();status.setText("No private test node paired");refresh();
    }
    private boolean locked(){try{return EnrollmentStore.locked(activity);}catch(Exception e){return true;}}
    void ready(){ready=true;status.setText(locked()?"Private test pairing locked":"No private test node paired");refresh();}
    void resumed(){foreground=true;refresh();}
    void paused(){foreground=false;epoch++;if(pending!=null)status.setText("Pairing cancelled");clear();refresh();}
    void destroyed(){foreground=false;epoch++;clear();}
    private void refresh(){
        boolean available=ready&&foreground&&!busy&&!locked()&&wallet.isEnabled();
        choose.setEnabled(available&&pending==null);
        confirm.setEnabled(available&&pending!=null);cancel.setEnabled(available&&pending!=null);
        int visibility=pending==null?View.GONE:View.VISIBLE;
        preview.setVisibility(visibility);fingerprint.setVisibility(visibility);confirm.setVisibility(visibility);cancel.setVisibility(visibility);
    }
    private void clear(){
        if(pending!=null){Arrays.fill(pending,(byte)0);pending=null;}
        preview.setText("");fingerprint.setText("");
    }
    private void choose(){
        if(!ready||!foreground||busy||locked()||!wallet.isEnabled())return;
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");intent.putExtra(Intent.EXTRA_LOCAL_ONLY,true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{activity.startActivityForResult(intent,PICK);}catch(RuntimeException e){status.setText("Private file picker unavailable");}
    }
    void result(int result,Intent data){
        if(result!=Activity.RESULT_OK||data==null||data.getData()==null){clear();status.setText("Pairing cancelled");refresh();return;}
        Uri uri=data.getData();
        if(!"content".equals(uri.getScheme())||locked()||busy){clear();status.setText("Private test pairing rejected");refresh();return;}
        final long request=epoch;busy=true;refresh();
        new Thread(()->{
            byte[] bytes=null;
            byte[] buffer=new byte[PairingEnvelope.MAX+1];
            try(InputStream in=activity.getContentResolver().openInputStream(uri)){
                if(in==null)throw new java.io.IOException();
                int used=0,n;
                while((n=in.read(buffer,used,buffer.length-used))!=-1){
                    if(n<=0||used+n>PairingEnvelope.MAX)throw new java.io.IOException();used+=n;
                }
                if(used>0)bytes=Arrays.copyOf(buffer,used);
            }catch(Exception ignored){}finally{Arrays.fill(buffer,(byte)0);}
            final byte[] raw=bytes;
            activity.runOnUiThread(()->{
                busy=false;
                if(activity.isDestroyed()||activity.isFinishing()||!foreground||request!=epoch){if(raw!=null)Arrays.fill(raw,(byte)0);return;}
                preview(raw);
            });
        },"trident-pair-import").start();
    }
    // The same preview boundary used by the real document picker and disposable
    // instrumentation. Ownership of raw transfers here; no mutation or request.
    void preview(byte[] raw){
        clear();
        try{
            if(raw==null||!ready||!foreground||busy||locked()||!wallet.isEnabled())throw new java.io.IOException();
            String host=PairingEnvelope.inspectHost(raw,System.currentTimeMillis());
            pending=raw;
            preview.setText("REGTEST ONLY · "+host+":19473\nFile fingerprint: "+PairingEnvelope.fingerprint(raw)+"\nCompare with your independently supplied node fingerprint before confirming.");
            status.setText("Review private test pairing");
        }catch(Exception e){if(raw!=null)Arrays.fill(raw,(byte)0);clear();status.setText("Private test pairing rejected");}
        refresh();
    }
    private void confirm(){
        if(!ready||!foreground||busy||locked()||pending==null||!wallet.isEnabled())return;
        String expected=fingerprint.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
        byte[] raw=pending;pending=null;clear();busy=true;wallet.setEnabled(false);refresh();
        status.setText("Confirming private test pairing…");
        new Thread(()->{
            boolean ok=false;
            try{EnrollmentStore.confirm(activity,raw,expected);ok=true;}catch(Exception|LinkageError ignored){}
            finally{Arrays.fill(raw,(byte)0);}
            final boolean verified=ok;
            activity.runOnUiThread(()->{
                if(activity.isDestroyed()||activity.isFinishing())return;
                busy=false;wallet.setEnabled(true);
                status.setText(verified?"Private test node paired":"Private test pairing rejected");
                refresh();
            });
        },"trident-pair-confirm").start();
    }
}
