package org.lionshare.trident.walletlab;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import java.util.concurrent.atomic.AtomicReference;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.security.KeyStore;
import java.util.Arrays;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Separate test APK only. Drives the real Activity without altering its secure window. */
public final class WalletLabInstrumentation extends Instrumentation {
    private String phaseName;
    private String pairStage="start";
    @Override public void onCreate(Bundle arguments) {
        phaseName=arguments.getString("storage_phase","create");
        super.onCreate(arguments);
        start();
    }

    private static View findText(View v, String expected, boolean prefix) {
        if (v instanceof TextView) {
            String actual = ((TextView)v).getText().toString();
            if (prefix ? actual.startsWith(expected) : actual.equals(expected)) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup)v;
            for (int i=0; i<g.getChildCount(); i++) {
                View found = findText(g.getChildAt(i), expected, prefix);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void require(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }

    private void pairPreview(Activity lab,byte[] raw){runOnMainSync(()->((WalletLab)lab).enrollment.preview(raw.clone()));}
    private void pairClick(Activity lab,String label){
        runOnMainSync(()->{View button=findText(lab.getWindow().getDecorView(),label,false);
            require(button instanceof Button&&button.isEnabled()&&button.performClick(),"pair button unavailable");});
    }
    private void pairFingerprint(Activity lab,String value){
        runOnMainSync(()->{android.widget.EditText field=lab.getWindow().getDecorView().findViewWithTag("pair-fingerprint");field.setText(value);});
    }
    private void pairStatus(Activity lab,String expected){
        AtomicReference<Boolean> match=new AtomicReference<>(false);
        for(int i=0;i<120;i++){
            runOnMainSync(()->{TextView status=lab.getWindow().getDecorView().findViewWithTag("pair-status");match.set(expected.contentEquals(status.getText()));});
            if(match.get())return;SystemClock.sleep(250);
        }
        throw new AssertionError("pair status not reached");
    }
    private void verifyEnrollment(Activity lab,File cursor)throws Exception{
        File dir=getTargetContext().getNoBackupFilesDir(),input=new File(dir,"ci-enrollment-input"),hash=new File(dir,"ci-enrollment-fingerprint"),encrypted=new File(dir,EnrollmentStore.FILE);
        byte[] raw=Files.readAllBytes(input.toPath());String expected=new String(Files.readAllBytes(hash.toPath()),StandardCharsets.US_ASCII);
        try{
            require(!EnrollmentStore.locked(lab)&&EnrollmentStore.open(lab)==null&&!cursor.exists(),"not initially unpaired");
            pairStage="malformed";byte[] malformed=raw.clone();malformed[0]^=1;pairPreview(lab,malformed);Arrays.fill(malformed,(byte)0);
            pairStatus(lab,"Private test pairing rejected");require(!encrypted.exists()&&!EnrollmentStore.locked(lab),"invalid pairing persisted");
            pairStage="cancel";pairPreview(lab,raw);pairStatus(lab,"Review private test pairing");pairClick(lab,"Cancel pairing");pairStatus(lab,"Pairing cancelled");
            require(!encrypted.exists()&&!EnrollmentStore.locked(lab),"cancelled pairing persisted");
            pairStage="fingerprint";pairPreview(lab,raw);pairStatus(lab,"Review private test pairing");pairFingerprint(lab,"0".repeat(64));pairClick(lab,"Confirm private test pairing");
            pairStatus(lab,"Private test pairing rejected");require(!encrypted.exists()&&!EnrollmentStore.locked(lab),"wrong fingerprint persisted");
            pairStage="valid";pairPreview(lab,raw);pairStatus(lab,"Review private test pairing");pairFingerprint(lab,expected);pairClick(lab,"Confirm private test pairing");
            pairStatus(lab,"Private test node paired");require(encrypted.isFile()&&EnrollmentStore.locked(lab)&&!cursor.exists(),"pairing commit or no-request gate failed");
            PairingEnvelope pair=EnrollmentStore.open(lab);require(pair!=null&&pair.fingerprint.equals(expected),"pairing reopen failed");
            byte[] token=pair.token();pair.clearToken();byte[] cipher=Files.readAllBytes(encrypted.toPath());
            String ascii=new String(cipher,StandardCharsets.ISO_8859_1);
            StringBuilder tokenHex=new StringBuilder(64);for(byte x:token)tokenHex.append(Character.forDigit((x>>>4)&15,16)).append(Character.forDigit(x&15,16));
            require(!ascii.contains(PairingEnvelope.HEADER)&&!ascii.contains("submitToken=")&&!ascii.contains(tokenHex.toString()),"plaintext enrollment stored");
            Arrays.fill(token,(byte)0);
            require(!WalletLab.nativeValidateTestRecipient("nolgar1aaaaaaaaaaa".getBytes(StandardCharsets.US_ASCII)),"malformed native recipient accepted");
            pairStage="replacement";boolean rejected=false;
            try{EnrollmentStore.confirm(lab,raw,expected);}catch(Exception e){rejected=true;}
            require(rejected&&Arrays.equals(cipher,Files.readAllBytes(encrypted.toPath()))&&!cursor.exists(),"re-pair replaced immutable record");
            runOnMainSync(()->{View choose=findText(lab.getWindow().getDecorView(),"Choose private test pairing file",false);require(choose!=null&&!choose.isEnabled(),"replacement UI enabled");});
        }finally{Arrays.fill(raw,(byte)0);Files.deleteIfExists(input.toPath());Files.deleteIfExists(hash.toPath());}
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            File record=new File(getTargetContext().getNoBackupFilesDir(),LabVault.FILE);
            require(Arrays.asList("create","enroll","send_review","send_submit","send_pending","send_forged_before","send_spent","send_spent_reopen","send_pair_tamper","send_forged","send_wrongkey","send_tls_wrong","send_restore").contains(phaseName),"unknown storage phase");
            if("create".equals(phaseName)) require(!record.exists(),"vault unexpectedly exists");
            else require(record.isFile() && record.length()==72,"vault missing or wrong length");
            byte[] authentic = "tamper".equals(phaseName) ? Files.readAllBytes(record.toPath()) : null;
            if("tamper".equals(phaseName)) {
                try(RandomAccessFile out=new RandomAccessFile(record,"rw")){
                    long end=out.length()-1;out.seek(end);int b=out.readUnsignedByte();out.seek(end);
                    out.writeByte(b^1);
                }
            }
            if("missing_key".equals(phaseName)){
                KeyStore keystore=KeyStore.getInstance("AndroidKeyStore");keystore.load(null);
                require(keystore.containsAlias(LabVault.ALIAS),"expected encryption key missing");
                keystore.deleteEntry(LabVault.ALIAS);
            }
            byte[] before=record.exists()?Files.readAllBytes(record.toPath()):null;
            File cursor=new File(getTargetContext().getNoBackupFilesDir(),SyncStore.RECORD);
            byte[] cursorBefore=cursor.exists()?Files.readAllBytes(cursor.toPath()):null;
            File encrypted=new File(getTargetContext().getNoBackupFilesDir(),EnrollmentStore.FILE);
            byte[] pairedBefore=encrypted.isFile()?Files.readAllBytes(encrypted.toPath()):null;
            if("send_pair_tamper".equals(phaseName)){
                require(pairedBefore!=null&&pairedBefore.length>32,"pair record missing");byte[] damaged=pairedBefore.clone();damaged[damaged.length-1]^=1;Files.write(encrypted.toPath(),damaged);
                boolean rejected=false;try{EnrollmentStore.open(getTargetContext());}catch(Exception e){rejected=true;}
                require(rejected&&EnrollmentStore.locked(getTargetContext()),"tampered pairing opened");
            }

            Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(getTargetContext().getPackageName(),
                              "org.lionshare.trident.walletlab.WalletLab")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Activity lab = startActivitySync(intent);
            waitForIdleSync();
            AtomicReference<String> phase = new AtomicReference<>("not ready");
            runOnMainSync(() -> {
                View root = lab.getWindow().getDecorView();
                if ((lab.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE)==0) {
                    phase.set("secure window flag missing"); return;
                }
                View fail = findText(root, "FAIL", true);
                if (fail instanceof TextView) {
                    phase.set(((TextView)fail).getText().toString()); return;
                }
                View ready = findText(root,"Ready for paired test",false);
                View control = findText(root,"Open test wallet",false);
                if (ready==null || !(control instanceof Button) || !control.isEnabled() || !control.isShown()) {
                    phase.set("visible enabled test controls missing"); return;
                }
                phase.set(control.performClick() ? "clicked" : "click failed");
            });
            require("clicked".equals(phase.get()), phase.get());
            AtomicReference<String> status = new AtomicReference<>("waiting for result");
            AtomicReference<String> storage = new AtomicReference<>("waiting for storage");
            for (int i=0; i<120; i++) {
                runOnMainSync(() -> {
                    View root = lab.getWindow().getDecorView();
                    View pass = findText(root,"PASS · native address and recovery checks",true);
                    View fail = findText(root,"FAIL · native check",true);
                    if (pass instanceof TextView) status.set(((TextView)pass).getText().toString());
                    else if (fail instanceof TextView) status.set(((TextView)fail).getText().toString());
                    View st=findText(root,"PASS · protected test wallet",true);
                    if(st==null)st=findText(root,"FAIL · protected storage",true);
                    if(st instanceof TextView)storage.set(((TextView)st).getText().toString());
                });
                if (status.get().startsWith("FAIL") || (status.get().startsWith("PASS") && (storage.get().startsWith("PASS") || storage.get().startsWith("FAIL")))) break;
                SystemClock.sleep(250);
            }
            require(status.get().startsWith("PASS · native address and recovery checks ("),status.get());
            String expected="create".equals(phaseName)?"PASS · protected test wallet created":
                    !"create".equals(phaseName)?"PASS · protected test wallet reopened":
                    "FAIL · protected storage did not pass";
            require(storage.get().equals(expected),"storage outcome: "+storage.get());
            require(record.length()==72,"vault record length changed");
            if(before!=null)require(Arrays.equals(before,Files.readAllBytes(record.toPath())),
                "existing vault was unexpectedly overwritten");
            if("missing_key".equals(phaseName)){
                KeyStore keystore=KeyStore.getInstance("AndroidKeyStore");keystore.load(null);
                require(!keystore.containsAlias(LabVault.ALIAS),"missing key unexpectedly regenerated");
            }
            // Test harness only: restore original encrypted record so the next
            // missing-key test isolates key loss rather than corrupted bytes.
            if(authentic!=null)Files.write(record.toPath(),authentic);
            String expectedAddressState="visible";
            AtomicReference<String> actualAddress=new AtomicReference<>("");
            AtomicReference<String> visibility=new AtomicReference<>("missing");
            AtomicReference<String> receipt=new AtomicReference<>("missing");
            runOnMainSync(()->{
                View root=lab.getWindow().getDecorView();
                View addr=root.findViewWithTag("regtest-receive-address");
                if(addr instanceof TextView){
                    actualAddress.set(((TextView)addr).getText().toString());
                    visibility.set(addr.getVisibility()==View.VISIBLE?"visible":"locked");
                }
                View receiptView=root.findViewWithTag("ci-test-receipt");
                if(receiptView instanceof TextView)receipt.set(((TextView)receiptView).getText().toString());
                require(findText(root,"Paired test checkpoints only",false)!=null,"offline balance label missing");
                require(findText(root,"REGTEST ONLY · never send mainnet NPT here",false)!=null,"regtest warning missing");
            });
            require(visibility.get().equals(expectedAddressState),"receive view state mismatch");
            boolean firstPaid=Arrays.asList("receipt","receipt_reopen","send_review","send_submit","send_pending").contains(phaseName);
            boolean secondPaid=Arrays.asList("receipt_second","receipt_second_reopen").contains(phaseName);
            boolean spent=Arrays.asList("send_spent","send_spent_reopen","send_restore").contains(phaseName);
            String balance=firstPaid?"0.10000000 test NPT · block 2 · 1 unspent output":
                    secondPaid?"0.30000000 test NPT · block 3 · 2 unspent outputs":spent?"0.00000000 test NPT · block 3 · 0 unspent outputs":"— NPT · no verified test balance";
            require(receipt.get().equals(balance),"checkpoint balance state mismatch");
            result.putString("receipt_state",firstPaid?"exact_0.1":secondPaid?"exact_0.3":spent?"exact_0":"unavailable");
            File proof=new File(getTargetContext().getNoBackupFilesDir(),"ci-receive-address.sha256");
            if(expectedAddressState.equals("visible")){
                require(actualAddress.get().startsWith("nolgar1") && actualAddress.get().length()>16,"invalid regtest display");
                byte[] digest=MessageDigest.getInstance("SHA-256").digest(actualAddress.get().getBytes(StandardCharsets.UTF_8));
                if("create".equals(phaseName)) {
                    require(!proof.exists(),"unexpected CI digest state");
                    Files.write(proof.toPath(),digest);
                    // Only public address exported to CI; protected seed never leaves the app.
                    Files.write(new File(getTargetContext().getNoBackupFilesDir(),"ci-public-address.txt").toPath(),actualAddress.get().getBytes(StandardCharsets.UTF_8));
                    require("".equals(WalletLab.nativeReceiveAddress(new byte[24])),"zero entropy accepted");
                    require("".equals(WalletLab.nativeReceiveAddress(new byte[23])),"invalid entropy length accepted");
                } else require(Arrays.equals(digest,Files.readAllBytes(proof.toPath())),"receive address changed across restart");
            }else require(actualAddress.get().isEmpty(),"locked view retained address");
            File pending = new File(getTargetContext().getNoBackupFilesDir(),"ci-public-send.json");
            if("enroll".equals(phaseName)){verifyEnrollment(lab,cursor);result.putString("enrollment_state","TRIDENT_ANDROID_EXPLICIT_PAIRING_CONFIRMED");}
            if("send_review".equals(phaseName)){
                require(!pending.exists(),"test send exists without consent");
                runOnMainSync(()->{
                    View root=lab.getWindow().getDecorView();
                    View plan=findText(root,"Recipient: nolgar1",true);
                    View button=findText(root,"Prepare 0.09 test NPT",false);
                    View check=findText(root,"I agree to disclose the disposable input details",true);
                    require(plan instanceof TextView && ((TextView)plan).getText().toString().contains("Fee: 0.01000000 test NPT"),"send review missing");
                    require(button instanceof Button&&!button.isEnabled()&&check instanceof android.widget.CheckBox&&check.isEnabled(),"consent control missing");
                    button.performClick();require(!pending.exists(),"prepared without consent");
                    ((android.widget.CheckBox)check).setChecked(true);
                    require(button.isEnabled()&&button.performClick(),"failed to prepare with consent");
                });
                AtomicReference<Boolean> prepared=new AtomicReference<>(false);
                for(int i=0;i<120;i++){
                    runOnMainSync(()->prepared.set(findText(lab.getWindow().getDecorView(),"Test transaction prepared · awaiting isolated node confirmation",false)!=null));
                    if(prepared.get())break;
                    SystemClock.sleep(250);
                }
                require(prepared.get()&&pending.isFile()&&pending.length()>0,"native public transaction not prepared");
                require(!new File(getTargetContext().getNoBackupFilesDir(),SyncStore.ATTEMPT).exists(),"prepared without submission consent");
                result.putString("send_state","consented_prepared");
            } else if("send_submit".equals(phaseName)){
                File attempt=new File(getTargetContext().getNoBackupFilesDir(),SyncStore.ATTEMPT);
                require(pending.isFile()&&!attempt.exists(),"pending or initial attempt invalid");
                byte[] original=Files.readAllBytes(pending.toPath());
                runOnMainSync(()->{
                    View submit=findText(lab.getWindow().getDecorView(),"Submit prepared test send",false);
                    View plan=findText(lab.getWindow().getDecorView(),"Recipient: nolgar1",true);require(plan instanceof TextView&&((TextView)plan).getText().toString().contains("Fee: 0.01000000 test NPT"),"prepared recipient and fee missing");
                    require(submit instanceof Button&&submit.isEnabled()&&submit.performClick(),"explicit submit unavailable");
                });
                AtomicReference<Boolean> queued=new AtomicReference<>(false);
                for(int i=0;i<120;i++){
                    runOnMainSync(()->queued.set(findText(lab.getWindow().getDecorView(),"Test transaction queued · awaiting isolated node confirmation",false)!=null));
                    if(queued.get())break;SystemClock.sleep(250);
                }
                require(queued.get()&&attempt.isFile()&&attempt.length()==64,"relay submission not queued");
                require(Arrays.equals(original,Files.readAllBytes(pending.toPath())),"pending changed on submit");
                runOnMainSync(()->{
                    View submit=findText(lab.getWindow().getDecorView(),"Submit prepared test send",false);
                    require(submit instanceof Button&&!submit.isEnabled(),"repeat submit enabled");submit.performClick();
                });
                result.putString("send_state","submitted_once");
            } else if(Arrays.asList("send_pending","send_forged_before","send_spent","send_spent_reopen","send_pair_tamper","send_forged","send_wrongkey","send_tls_wrong","send_restore").contains(phaseName)){
                require(pending.isFile()&&pending.length()>0,"pending state lost");
                require(new File(getTargetContext().getNoBackupFilesDir(),SyncStore.ATTEMPT).length()==64,"submission attempt lost");
                byte[] original=Files.readAllBytes(pending.toPath());
                if(spent){
                    File dir=getTargetContext().getNoBackupFilesDir();
                    org.json.JSONObject stored=new org.json.JSONObject(new String(Files.readAllBytes(cursor.toPath()),StandardCharsets.UTF_8));
                    PairingEnvelope pair=EnrollmentStore.open(lab);require(pair!=null,"encrypted pairing unavailable");pair.clearToken();
                    byte[] blocks=java.util.Base64.getDecoder().decode(stored.getString("payload"));
                    byte[] cp=new org.json.JSONObject().put("network","regtest").put("address",actualAddress.get())
                        .put("first",pair.first).put("recipient",pair.recipient)
                        .put("height",stored.getInt("height")).put("tip",stored.getString("tip")).toString().getBytes(StandardCharsets.UTF_8);
                    require(WalletLab.nativeVerifyTestSendInclusion(blocks,cp,original),"exact transaction inclusion missing");
                    require(pair.fingerprint.equals(stored.getString("pair"))&&EnrollmentStore.locked(lab),"pairing cursor not bound");
                    require(!WalletLab.nativeVerifyTestSendInclusion(blocks,cp,new byte[]{0}),"malformed public transaction accepted");
                }
                runOnMainSync(()->{
                    View root=lab.getWindow().getDecorView();
                    View button=findText(root,"Prepare 0.09 test NPT",false);
                    require(button instanceof Button&&!button.isEnabled(),"repeat send enabled");
                    View submit=findText(root,"Submit prepared test send",false);
                    require(submit instanceof Button&&!submit.isEnabled(),"repeat submission enabled");submit.performClick();

                    require(findText(root,spent?"Test send included at verified checkpoint · no repeat send":Arrays.asList("send_forged","send_forged_before","send_wrongkey","send_tls_wrong","send_pair_tamper").contains(phaseName)?"Pending test transaction · checkpoint unavailable":"Submission attempted · awaiting isolated node confirmation",false)!=null,"pending status mismatch");
                    button.performClick();
                });
                require(Arrays.equals(original,Files.readAllBytes(pending.toPath())),"pending transaction changed");
                result.putString("send_state",spent?"spent_no_repeat":"pending_no_repeat");
            }
            boolean rejected=Arrays.asList("send_forged_before","send_forged","send_wrongkey","send_tls_wrong","send_pair_tamper").contains(phaseName);
            if(rejected)require(cursorBefore!=null&&Arrays.equals(cursorBefore,Files.readAllBytes(cursor.toPath())),"rejected sync changed stored cursor");
            if(firstPaid||spent){
                org.json.JSONObject stored=new org.json.JSONObject(new String(Files.readAllBytes(cursor.toPath()),StandardCharsets.UTF_8));
                require(stored.getInt("height")== (firstPaid?2:3),"stored height mismatch");
                require(stored.getString("receipt").equals(firstPaid?"2|0.10000000|1":"3|0.00000000|0"),"stored receipt mismatch");
            }
            if("send_spent_reopen".equals(phaseName)){
                pairStage="replacement_after_sync";
                File dir=getTargetContext().getNoBackupFilesDir(),input=new File(dir,"ci-enrollment-input"),hash=new File(dir,"ci-enrollment-fingerprint");
                byte[] raw=Files.readAllBytes(input.toPath());String expectedFingerprint=new String(Files.readAllBytes(hash.toPath()),StandardCharsets.US_ASCII);
                byte[] beforePair=Files.readAllBytes(encrypted.toPath()),beforeCursor=Files.readAllBytes(cursor.toPath());
                try{
                    pairPreview(lab,raw);pairStatus(lab,"Private test pairing rejected");
                    boolean rejectedPair=false;try{EnrollmentStore.confirm(lab,raw,expectedFingerprint);}catch(Exception e){rejectedPair=true;}
                    require(rejectedPair&&Arrays.equals(beforePair,Files.readAllBytes(encrypted.toPath()))&&Arrays.equals(beforeCursor,Files.readAllBytes(cursor.toPath())),"paired cursor replacement occurred");
                    result.putString("enrollment_state","TRIDENT_ANDROID_PAIRED_CURSOR_REPLACEMENT_REJECTED");
                }finally{Arrays.fill(raw,(byte)0);Files.deleteIfExists(input.toPath());Files.deleteIfExists(hash.toPath());}
            }
            if("send_pair_tamper".equals(phaseName)){
                Files.write(encrypted.toPath(),pairedBefore);PairingEnvelope restored=EnrollmentStore.open(lab);require(restored!=null,"pair restore failed");restored.clearToken();
                result.putString("enrollment_state","TRIDENT_ANDROID_PAIRING_TAMPER_REJECTED");
            }
            if(pairedBefore!=null)require(Arrays.equals(pairedBefore,Files.readAllBytes(encrypted.toPath())),"pair ciphertext changed");
            result.putString("sync_result","TRIDENT_ANDROID_PRIVATE_ENROLLMENT_PHASE_OK");
            result.putString("receive_state",expectedAddressState);
            result.putString("storage_phase",phaseName);
            result.putString("storage_status",storage.get());
            result.putString("trident_result", "TRIDENT_ANDROID_JNI_UI_PASS");
            result.putString("trident_status", status.get());
            result.putString("stream", "\n"+status.get()+"\nTRIDENT_ANDROID_JNI_UI_PASS\n");
            runOnMainSync(lab::finish);
            finish(Activity.RESULT_OK,result);
        } catch (Throwable e) {
            result.putString("stream","\nPrivate enrollment instrumentation failed: "+phaseName+" / "+pairStage+" / "+e.getClass().getSimpleName()+"\n");
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}
