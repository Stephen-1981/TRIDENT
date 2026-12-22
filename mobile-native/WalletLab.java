package org.lionshare.trident.walletlab;
import android.app.Activity;
import android.os.Bundle;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.*;

public final class WalletLab extends Activity {
    private static native int nativeSelfTest();
    static native long nativeFingerprint(long a,long b,long c,int part);
    private static final int NAVY=0xff03111e, GOLD=0xffe8be73, PALE=0xffe3eaf0;
    private Button run;
    private TextView status, storageStatus;
    private boolean loaded;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView label(String text, int size, int color){
        TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);
        v.setPadding(0,dp(9),0,dp(9));return v;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(NAVY);getWindow().setNavigationBarColor(NAVY);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(NAVY);
        LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_VERTICAL);column.setPadding(dp(24),dp(24),dp(24),dp(24));
        scroll.addView(column);setContentView(scroll);
        TextView brand=label("TRIDENT",38,GOLD);brand.setTypeface(null,Typeface.BOLD);column.addView(brand);
        column.addView(label("NATIVE WALLET LAB · OFFLINE",14,GOLD));
        column.addView(label("On-device wallet check",25,PALE));
        column.addView(label("Tests two disposable wallet derivations, recovery and network validation using Neptune’s native code. Also creates or reopens a disposable encrypted test wallet. No seed or address is displayed. Never use this lab for real funds.",16,PALE));
        status=label("Ready for offline test",18,PALE);status.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);column.addView(status);
        storageStatus=label("Protected test storage not checked",16,PALE);column.addView(storageStatus);
        run=new Button(this);run.setText("Run native check");run.setAllCaps(false);run.setTextColor(NAVY);run.setBackgroundTintList(ColorStateList.valueOf(GOLD));run.setMinHeight(dp(56));column.addView(run);
        try{System.loadLibrary("trident_android_jni");loaded=true;}catch(LinkageError e){android.util.Log.e("TRIDENTWalletLab","Native library could not load",e);status.setText("FAIL · native library unavailable");run.setEnabled(false);}
        run.setOnClickListener(v->startCheck());
    }
    private void startCheck(){
        if(!loaded||!run.isEnabled())return;
        run.setEnabled(false);status.setText("Running native check…");storageStatus.setText("Checking protected test storage…");
        new Thread(()->{
            long start=android.os.SystemClock.elapsedRealtime();
            int result=0;
            try{result=nativeSelfTest();}catch(LinkageError ignored){}
            final boolean ok=result==1;
            String vaultResult="FAIL · protected storage did not pass";
            if(ok)try{vaultResult=LabVault.check(this)?"PASS · protected test wallet created":"PASS · protected test wallet reopened";}catch(Exception | LinkageError ignored){}
            final String storageResult=vaultResult;
            final long elapsed=android.os.SystemClock.elapsedRealtime()-start;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                status.setText(ok?"PASS · native address and recovery checks ("+elapsed+" ms)":"FAIL · native check did not pass");
                status.setTextColor(ok?GOLD:0xffffa2a2);
                storageStatus.setText(storageResult);storageStatus.setTextColor(storageResult.startsWith("PASS")?GOLD:0xffffa2a2);
                run.setEnabled(true);
            });
        },"trident-test").start();
    }
}
