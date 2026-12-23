package org.lionshare.trident.walletlab;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Build;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.webkit.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Approved public-artwork navigation shell. No wallet object, bridge, mutable
 * Web state, script, external navigation or secret crosses this Activity. */
public final class PilotVoyage extends Activity {
    private WebView page;
    
    private static final String ORIGIN="https://trident.invalid/";
    static final String SECTION="org.lionshare.trident.walletlab.pilot.section";
    static String nativeSection(String url,boolean mainFrame,boolean gesture){
        if(!mainFrame||!gesture||url==null)return null;
        for(String key:new String[]{"wallet","receive","send","pair","recovery"})
            if((ORIGIN+"native/"+key).equals(url))return key;
        return null;
    }
    static String shellPage(String url,boolean mainFrame,boolean gesture){
        if(!mainFrame||!gesture||url==null)return null;
        for(String key:new String[]{"home"})
            if((ORIGIN+"shell/"+key).equals(url))return key;
        return null;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(null);
        page=new WebView(this);page.setBackgroundColor(0xff030f1b);
        // Same safe-area structure as approved Android/Voyage.java.
        FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(0xff030f1b);
        frame.addView(page,new FrameLayout.LayoutParams(-1,-1));
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            frame.setOnApplyWindowInsetsListener((v,i)->{
                android.graphics.Insets safe=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(safe.left,safe.top,safe.right,safe.bottom);return WindowInsets.CONSUMED;
            });
        }else frame.setFitsSystemWindows(true);
        setContentView(frame);frame.requestApplyInsets();
        WebSettings s=page.getSettings();
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true);s.setDomStorageEnabled(false);
        s.setJavaScriptEnabled(true);s.setGeolocationEnabled(false);s.setSupportMultipleWindows(false);
        page.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest request){
                String url=request.getUrl().toString();
                String next=shellPage(url,request.isForMainFrame(),request.hasGesture());
                if(next!=null){show(next);return true;}
                String action=nativeSection(url,request.isForMainFrame(),request.hasGesture());
                if(action!=null){
                    // Explicit non-exported Activity, fixed local section hint
                    // only. Never execute a wallet action from a URL.
                    Intent i=new Intent(PilotVoyage.this,WalletLab.class);
                    i.putExtra(SECTION,action);startActivity(i);
                }
                return true;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView w,String url){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest request){
                return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
            }
        });
        show("home");
    }
    private void show(String next){
        if(!"home".equals(next))return;
        String name="pilot-voyage.html";
        try(InputStream in=getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){if(out.size()+n>4*1024*1024)throw new IOException("shell bound");out.write(b,0,n);}
            page.loadDataWithBaseURL(ORIGIN,new String(out.toByteArray(),StandardCharsets.UTF_8),"text/html",null,ORIGIN);
        }catch(IOException e){finish();}
    }
    @Override public void onBackPressed(){show("home");}
    @Override protected void onDestroy(){if(page!=null){page.destroy();page=null;}super.onDestroy();}
}
