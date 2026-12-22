package org.lionsshare.trident.demo;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class Voyage extends Activity {
    private WebView page;
    private static final String ORIGIN = "https://trident.invalid/";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        page = new WebView(this);
        page.setBackgroundColor(0xff030f1b);
        page.setOnApplyWindowInsetsListener((v, i) -> {
            v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                         i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
            return i.consumeSystemWindowInsets();
        });
        setContentView(page);
        WebSettings s = page.getSettings();
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true);
        s.setDomStorageEnabled(true);
        s.setJavaScriptEnabled(true);
        page.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) {
                return true;
            }
        });
        try (InputStream in = getAssets().open("voyage.html");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[16384];
            int n;
            while ((n = in.read(chunk)) != -1) out.write(chunk, 0, n);
            page.loadDataWithBaseURL(ORIGIN, new String(out.toByteArray(), StandardCharsets.UTF_8),
                                      "text/html", null, ORIGIN);
        } catch (IOException ex) {
            throw new IllegalStateException("Missing demo", ex);
        }
    }

    @Override public void onBackPressed() {
        page.evaluateJavascript("(() => {const d=document.querySelector('#cardPreview[open]')||document.querySelector('dialog[open]');"
            + "if(!d)return false; if(d.id==='induction')leaveCourt(false);else d.close();return true})()",
            closed -> {
                if (isFinishing() || isDestroyed() || "true".equals(closed)) return;
                if (page.canGoBack()) page.goBack(); else finish();
            });
    }
    @Override protected void onDestroy() {
        page.destroy();
        super.onDestroy();
    }
}
