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

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            File record=new File(getTargetContext().getNoBackupFilesDir(),LabVault.FILE);
            require(Arrays.asList("create","reopen","receipt","receipt_reopen","receipt_second","receipt_second_reopen","forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged","tamper","missing_key").contains(phaseName),"unknown storage phase");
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
                View ready = findText(root,"Ready for offline test",false);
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
                    Arrays.asList("reopen","receipt","receipt_reopen","receipt_second","receipt_second_reopen","forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged").contains(phaseName)?"PASS · protected test wallet reopened":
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
            String expectedAddressState=Arrays.asList("create","reopen","receipt","receipt_reopen","receipt_second","receipt_second_reopen","forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged").contains(phaseName)?"visible":"locked";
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
                require(findText(root,"Unavailable · no node connected",false)!=null,"offline balance label missing");
                require(findText(root,"REGTEST ONLY · never send mainnet NPT here",false)!=null,"regtest warning missing");
            });
            require(visibility.get().equals(expectedAddressState),"receive view state mismatch");
            boolean firstPaid=Arrays.asList("receipt","receipt_reopen","send_review","send_pending").contains(phaseName);
            boolean secondPaid=Arrays.asList("receipt_second","receipt_second_reopen").contains(phaseName);
            boolean spent=Arrays.asList("send_spent","send_spent_reopen").contains(phaseName);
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
                result.putString("send_state","consented_prepared");
            } else if(Arrays.asList("send_pending","send_spent","send_spent_reopen","send_forged").contains(phaseName)){
                require(pending.isFile()&&pending.length()>0,"pending state lost");
                byte[] original=Files.readAllBytes(pending.toPath());
                if(spent){
                    File dir=getTargetContext().getNoBackupFilesDir();
                    byte[] blocks=Files.readAllBytes(new File(dir,"ci-receipt-blocks.json").toPath());
                    byte[] cp=Files.readAllBytes(new File(dir,"ci-receipt-checkpoint.json").toPath());
                    require(WalletLab.nativeVerifyTestSendInclusion(blocks,cp,original),"exact transaction inclusion missing");
                    require(!WalletLab.nativeVerifyTestSendInclusion(blocks,cp,new byte[]{0}),"malformed public transaction accepted");
                }
                runOnMainSync(()->{
                    View root=lab.getWindow().getDecorView();
                    View button=findText(root,"Prepare 0.09 test NPT",false);
                    require(button instanceof Button&&!button.isEnabled(),"repeat send enabled");
                    require(findText(root,spent?"Test send included at verified checkpoint · no repeat send":"send_forged".equals(phaseName)?"Pending test transaction · checkpoint unavailable":"Test transaction prepared · awaiting isolated node confirmation",false)!=null,"pending status mismatch");
                    button.performClick();
                });
                require(Arrays.equals(original,Files.readAllBytes(pending.toPath())),"pending transaction changed");
                result.putString("send_state",spent?"spent_no_repeat":"pending_no_repeat");
            }
            result.putString("receive_state",expectedAddressState);
            result.putString("storage_phase",phaseName);
            result.putString("storage_status",storage.get());
            result.putString("trident_result", "TRIDENT_ANDROID_JNI_UI_PASS");
            result.putString("trident_status", status.get());
            result.putString("stream", "\n"+status.get()+"\nTRIDENT_ANDROID_JNI_UI_PASS\n");
            runOnMainSync(lab::finish);
            finish(Activity.RESULT_OK,result);
        } catch (Throwable e) {
            result.putString("stream","\nWallet Lab instrumentation failed: "+e.getClass().getSimpleName()+": "+e.getMessage()+"\n");
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}
