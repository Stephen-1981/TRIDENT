package org.lionshare.trident.walletlab;
import android.app.Activity;
import android.os.Bundle;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;

/** Offline native wallet interface, isolated regtest only. */
public final class WalletLab extends Activity {
    private static native int nativeSelfTest();
    static native long nativeFingerprint(long a,long b,long c,int part);
    static native String nativeReceiveAddress(byte[] entropy);
    static native String nativeScanReceipt(byte[] entropy,byte[] blocks,byte[] checkpoint);

    static native boolean nativeVerifyTestSendInclusion(byte[] blocks,byte[] checkpoint,byte[] pending);
    static native String nativeBuildTestSend(byte[] entropy,byte[] blocks,byte[] checkpoint,byte[] recipient,byte[] tip,boolean consent);

    private static final int NAVY=0xff03111e, GOLD=0xffe8be73, PALE=0xffe3eaf0;
    private static final int MUTED=0xffa2b5c6, CARD=0xff0b2234, LINE=0xff254256;
    private Button run,sendButton;
    private CheckBox disclosure;
    private TextView sendPlan,sendStatus;
    private String reviewedRecipient="",reviewedTip="";
    private TextView status,storageStatus,receiveAddress,receiveState,receiptValue;
    private boolean loaded;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView label(String text,int size,int color){
        TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);
        v.setPadding(0,dp(5),0,dp(5));return v;
    }
    private GradientDrawable shape(int fill,int border){
        GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(20));
        d.setStroke(dp(1),border);return d;
    }
    private LinearLayout card(LinearLayout parent){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),dp(16),dp(18),dp(16));box.setBackground(shape(CARD,LINE));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(14);
        parent.addView(box,lp);return box;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(NAVY);getWindow().setNavigationBarColor(NAVY);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(NAVY);
        LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.TOP);column.setPadding(dp(20),dp(18),dp(20),dp(30));
        scroll.addView(column);setContentView(scroll);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon=new ImageView(this);icon.setImageResource(getResources().getIdentifier("trident","drawable",getPackageName()));
        icon.setContentDescription(null);header.addView(icon,new LinearLayout.LayoutParams(dp(50),dp(50)));
        LinearLayout headText=new LinearLayout(this);headText.setOrientation(LinearLayout.VERTICAL);headText.setPadding(dp(12),0,0,0);
        TextView brand=label("TRIDENT",27,GOLD);brand.setTypeface(null,Typeface.BOLD);headText.addView(brand);
        headText.addView(label("NEPTUNE CASH · WALLET",11,MUTED));header.addView(headText);column.addView(header);
        TextView mode=label("REGTEST  •  OFFLINE  •  TEST BUILD",12,GOLD);column.addView(mode);
        LinearLayout portfolio=card(column);
        portfolio.addView(label("WALLET BALANCE",12,MUTED));portfolio.addView(label("— NPT",34,PALE));
        portfolio.addView(label("Unavailable · no node connected",14,MUTED));
        portfolio.addView(label("VERIFIED TEST CHECKPOINT",12,GOLD));
        receiptValue=label("— NPT · no verified test balance",19,PALE);
        receiptValue.setTag("ci-test-receipt");portfolio.addView(receiptValue);
        portfolio.addView(label("Unspent at trusted test block · not a live balance",12,MUTED));
        run=new Button(this);run.setText("Open test wallet");run.setAllCaps(false);run.setTextColor(NAVY);
        run.setBackgroundTintList(ColorStateList.valueOf(GOLD));run.setMinHeight(dp(54));
        LinearLayout.LayoutParams runParams=new LinearLayout.LayoutParams(-1,-2);runParams.topMargin=dp(14);column.addView(run,runParams);

        LinearLayout receive=card(column);receive.addView(label("Receive test NPT",22,PALE));
        receive.addView(label("REGTEST ONLY · never send mainnet NPT here",12,GOLD));
        receiveState=label("Address locked until wallet opens",15,MUTED);receive.addView(receiveState);
        receiveAddress=label("",13,PALE);receiveAddress.setTypeface(Typeface.MONOSPACE);
        receiveAddress.setTextIsSelectable(false);receiveAddress.setTag("regtest-receive-address");
        receiveAddress.setVisibility(View.GONE);receive.addView(receiveAddress);

        LinearLayout locked=card(column);locked.addView(label("Wallet actions",18,PALE));
        locked.addView(label("Prepare test send",20,PALE));
        sendPlan=label("Unavailable · requires an isolated CI send fixture",13,MUTED);locked.addView(sendPlan);
        disclosure=new CheckBox(this);disclosure.setText("I agree to disclose the disposable input details if required by the test protocol.");
        disclosure.setTextColor(PALE);disclosure.setEnabled(false);locked.addView(disclosure);
        sendButton=new Button(this);sendButton.setText("Prepare 0.09 test NPT");sendButton.setAllCaps(false);sendButton.setEnabled(false);locked.addView(sendButton);
        sendStatus=label("No live network access · test only",13,GOLD);locked.addView(sendStatus);
        locked.addView(label("Swap and mining locked pending secure node integration.",13,MUTED));
        disclosure.setOnCheckedChangeListener((b,checked)->sendButton.setEnabled(checked&&!reviewedRecipient.isEmpty()&&run.isEnabled()));
        sendButton.setOnClickListener(v->prepareTestSend());
        LinearLayout checks=card(column);checks.addView(label("LOCAL WALLET CHECKS",12,MUTED));
        status=label("Ready for offline test",14,PALE);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);checks.addView(status);
        storageStatus=label("Protected test storage not checked",14,PALE);checks.addView(storageStatus);
        try{System.loadLibrary("trident_android_jni");loaded=true;}catch(LinkageError e){status.setText("FAIL · native library unavailable");run.setEnabled(false);}
        run.setOnClickListener(v->openWallet());
    }
    private void openWallet(){
        if(!loaded||!run.isEnabled())return;
        run.setEnabled(false);status.setText("Running native check…");storageStatus.setText("Checking protected test storage…");
        receiveAddress.setText("");receiveAddress.setVisibility(View.GONE);receiveState.setText("Opening protected test wallet…");
        receiptValue.setText("— NPT · no verified test balance");
        reviewedRecipient="";reviewedTip="";disclosure.setChecked(false);disclosure.setEnabled(false);sendButton.setEnabled(false);
        sendPlan.setText("Unavailable · requires an isolated CI send fixture");sendStatus.setText("No live network access · test only");
        new Thread(()->{
            long start=android.os.SystemClock.elapsedRealtime();
            int result=0;
            try{result=nativeSelfTest();}catch(LinkageError ignored){}
            final boolean ok=result==1;
            String vaultResult="FAIL · protected storage did not pass",address="",receipt="",recipient="",tip="";boolean pending=false;
            if(ok)try{
                LabVault.Opened opened=LabVault.check(this);
                vaultResult=opened.created?"PASS · protected test wallet created":"PASS · protected test wallet reopened";
                address=opened.address;receipt=opened.receipt;recipient=opened.recipient;tip=opened.tip;pending=opened.pending;
            }catch(Exception | LinkageError ignored){}
            final String storageResult=vaultResult,verifiedAddress=address,verifiedReceipt=receipt,planRecipient=recipient,planTip=tip;final boolean hasPending=pending;
            final long elapsed=android.os.SystemClock.elapsedRealtime()-start;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                status.setText(ok?"PASS · native address and recovery checks ("+elapsed+" ms)":"FAIL · native check did not pass");
                status.setTextColor(ok?GOLD:0xffffa2a2);storageStatus.setText(storageResult);
                storageStatus.setTextColor(storageResult.startsWith("PASS")?GOLD:0xffffa2a2);
                if(storageResult.startsWith("PASS") && !verifiedAddress.isEmpty()){
                    receiveState.setText("Native receiving address · index 0");receiveAddress.setText(verifiedAddress);receiveAddress.setVisibility(View.VISIBLE);
                    run.setText("Reopen test wallet");
                    if(hasPending){
                        sendStatus.setText(verifiedReceipt.isEmpty()?"Pending test transaction · checkpoint unavailable":verifiedReceipt.startsWith("3|0.00000000|0")?"Test send included at verified checkpoint · no repeat send":"Test transaction prepared · awaiting isolated node confirmation");
                    } else if(!planRecipient.isEmpty()){
                        reviewedRecipient=planRecipient;reviewedTip=planTip;
                        sendPlan.setText("Recipient: "+planRecipient+"\nAmount: 0.09000000 test NPT\nFee: 0.01000000 test NPT");
                        disclosure.setEnabled(true);
                    }
                    if(!verifiedReceipt.isEmpty()){
                        String[] fields=verifiedReceipt.split("\\|");
                        if(fields.length==3)receiptValue.setText(fields[1]+" test NPT · block "+fields[0]+" · "+fields[2]+("1".equals(fields[2])?" unspent output":" unspent outputs"));
                    }
                }else{receiveState.setText("Address unavailable · wallet remains locked");}
                run.setEnabled(true);
            });
        },"trident-test").start();
    }
    private void prepareTestSend(){
        if(!sendButton.isEnabled()||!disclosure.isChecked()||reviewedRecipient.isEmpty())return;
        String recipient=reviewedRecipient,tip=reviewedTip;
        reviewedRecipient="";reviewedTip="";sendButton.setEnabled(false);disclosure.setEnabled(false);run.setEnabled(false);
        sendStatus.setText("Preparing disposable test transaction locally…");
        new Thread(()->{
            boolean prepared=false;
            try{LabVault.prepareTestSend(this,recipient,tip);prepared=true;}catch(Exception|LinkageError ignored){}
            final boolean ok=prepared;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                sendStatus.setText(ok?"Test transaction prepared · awaiting isolated node confirmation":"Test send unavailable · reopen to review");
                run.setEnabled(true);
            });
        },"trident-test-send").start();
    }
}
