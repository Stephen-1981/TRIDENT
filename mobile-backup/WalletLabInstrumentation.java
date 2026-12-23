package org.lionshare.trident.walletlab;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.PersistableBundle;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.*;
import java.io.File;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

/** Tests only a newly generated disposable phrase; never prints any words. */
public final class WalletLabInstrumentation extends Instrumentation {
    private String phase;
    private String stage="startup";
    @Override public void onCreate(Bundle args){phase=args.getString("storage_phase","create");super.onCreate(args);start();}
    private static void require(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    private static View text(View root,String value){
        if(root instanceof TextView&&value.contentEquals(((TextView)root).getText()))return root;
        if(root instanceof ViewGroup){
            ViewGroup group=(ViewGroup)root;
            for(int i=0;i<group.getChildCount();i++){View found=text(group.getChildAt(i),value);if(found!=null)return found;}
        }
        return null;
    }
    private void click(Activity lab,String value){
        runOnMainSync(()->{View button=text(lab.getWindow().getDecorView(),value);require(button!=null&&button.isEnabled(),"enabled control missing");require(button.performClick(),"click failed");});
    }
    private String value(Activity lab,String tag){
        AtomicReference<String> result=new AtomicReference<>("");
        runOnMainSync(()->{View view=lab.getWindow().getDecorView().findViewWithTag(tag);require(view instanceof TextView,"tag missing");result.set(((TextView)view).getText().toString());});
        return result.get();
    }
    private void await(Activity lab,String tag,String expected){
        for(int i=0;i<120;i++){if(expected.equals(value(lab,tag)))return;SystemClock.sleep(250);}
        throw new AssertionError("expected state not reached");
    }
    private void enter(Activity lab,String value){
        runOnMainSync(()->{EditText input=lab.getWindow().getDecorView().findViewWithTag("backup-entry");require(input.isEnabled(),"entry disabled");input.setText(value);});
    }
    private ClipboardManager clipboard(Activity lab){return (ClipboardManager)lab.getSystemService(Activity.CLIPBOARD_SERVICE);}
    private void awaitFocus(Activity lab){
        AtomicReference<Boolean> focused=new AtomicReference<>(false);
        for(int i=0;i<80;i++){runOnMainSync(()->focused.set(lab.hasWindowFocus()));if(focused.get())return;SystemClock.sleep(100);}
        throw new AssertionError("activity focus unavailable");
    }
    private void assertCopied(Activity lab,String words){
        runOnMainSync(()->{
            ClipData clip=clipboard(lab).getPrimaryClip();
            require(clip!=null&&clip.getItemCount()==1&&words.contentEquals(clip.getItemAt(0).getText()),"clipboard contents mismatch");
            PersistableBundle meta=clip.getDescription().getExtras();
            require(meta!=null&&meta.getBoolean("android.content.extra.IS_SENSITIVE")&&meta.getString("org.lionshare.trident.clip-id")!=null,"sensitive clipboard metadata missing");
        });
    }
    private void replaceClipboard(Activity lab,String words){
        runOnMainSync(()->clipboard(lab).setPrimaryClip(ClipData.newPlainText("Disposable external test note",words)));
    }
    private void assertClipboardCleared(Activity lab){
        runOnMainSync(()->{ClipData clip=clipboard(lab).getPrimaryClip();require(clip==null||clip.getItemCount()==0,"app-owned clipboard retained after verification");});
    }
    private void awaitEnabled(Activity lab,String label){
        AtomicReference<Boolean> enabled=new AtomicReference<>(false);
        for(int i=0;i<120;i++){
            runOnMainSync(()->{View v=text(lab.getWindow().getDecorView(),label);enabled.set(v!=null&&v.isEnabled());});
            if(enabled.get())return;SystemClock.sleep(250);
        }
        throw new AssertionError("control not reenabled");
    }
    private void show(Activity lab){
        runOnMainSync(()->{View control=text(lab.getWindow().getDecorView(),"These are disposable test words only");require(control instanceof CheckBox&&control.isEnabled(),"consent missing");((CheckBox)control).setChecked(true);});
        click(lab,"Show test recovery words");
    }
    private String awaitWords(Activity lab){
        for(int i=0;i<120;i++){
            String phrase=value(lab,"backup-words");
            if(phrase.matches("[a-z]+( [a-z]+){17}"))return phrase;
            SystemClock.sleep(250);
        }
        throw new AssertionError("test recovery words unavailable");
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try {
            File dir=getTargetContext().getNoBackupFilesDir(),record=new File(dir,LabVault.FILE),marker=new File(dir,LabVault.BACKUP_MARKER),addressDigest=new File(dir,"ci-address-digest");
            boolean create="create".equals(phase);require(create||"reopen".equals(phase),"unknown phase");
            if(create)require(!record.exists()&&!marker.exists(),"unexpected wallet");
            else require(record.isFile()&&record.length()==72&&marker.isFile()&&marker.length()==32,"protected record missing");
            byte[] before=record.isFile()?Files.readAllBytes(record.toPath()):null;
            Activity lab=startActivitySync(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(getTargetContext().getPackageName(),"org.lionshare.trident.walletlab.WalletLab").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();stage="window_focus";awaitFocus(lab);
            stage="secure_window";
            require((lab.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0,"secure window flag missing");
            require(value(lab,"backup-words").isEmpty(),"words visible on startup");
            stage="open_wallet";click(lab,"Create or open test wallet");
            await(lab,"wallet-state","Protected test wallet open");
            String address=value(lab,"receive-address");require(address.startsWith("nolgar1")&&address.length()>16,"regtest address missing");
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(address.getBytes(StandardCharsets.UTF_8));
            if(create){
                stage="initial_reveal";Files.write(addressDigest.toPath(),digest);
                before=Files.readAllBytes(record.toPath());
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
                stage="reopen_verify";require(Arrays.equals(digest,Files.readAllBytes(addressDigest.toPath())),"address changed");
                await(lab,"backup-state","Backup verified on this device");
                show(lab);awaitWords(lab);
                runOnMainSync(()->lab.moveTaskToBack(true));
                await(lab,"backup-words","");
                require(value(lab,"backup-entry").isEmpty(),"entry remained after pause");
            }
            require(Arrays.equals(before,Files.readAllBytes(record.toPath())),"protected record changed");
            require(value(lab,"backup-words").isEmpty(),"words retained");
            runOnMainSync(lab::finish);
            result.putString("phase",phase);
            result.putString("backup_result","TRIDENT_ANDROID_BACKUP_REHEARSAL_PHASE_OK");
            result.putString("stream","\nTRIDENT_ANDROID_BACKUP_REHEARSAL_PHASE_OK\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable failure){
            // No user material, phrase, field contents or raw exception messages.
            result.putString("stream","\nDisposable recovery rehearsal failed at "+stage+": "+failure.getClass().getSimpleName()+"\n");
            if(failure instanceof AssertionError){
                String reason=failure.getMessage();
                // Print only explicitly enumerated, fixed labels authored by this test.
                if(java.util.Arrays.asList("activity focus unavailable","clipboard contents mismatch","sensitive clipboard metadata missing","app-owned clipboard retained after verification","expected state not reached","enabled control missing","click failed","hide failed","paste wrong words failed","wrong phrase wrote success marker","reveal changed phrase","paste changed words","backup marker missing","entry retained","saved note paste failed","control not reenabled","unrelated clipboard cleared","protected record changed","words retained","test recovery words unavailable","secure window flag missing","words visible on startup","regtest address missing","consent missing").contains(reason))result.putString("safe_failure",reason);
            }
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}
