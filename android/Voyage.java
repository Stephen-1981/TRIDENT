package org.lionsshare.trident.demo6;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Build;
import android.view.WindowInsets;
import android.widget.FrameLayout;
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
        // A fixed HTML footer uses the WebView bounds, ignoring WebView padding.
        // Constrain the entire child inside a native frame instead.
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(0xff030f1b);
        frame.addView(page, new FrameLayout.LayoutParams(-1, -1));
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            frame.setOnApplyWindowInsetsListener((v, i) -> {
                android.graphics.Insets safe = i.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return WindowInsets.CONSUMED;
            });
        } else {
            frame.setFitsSystemWindows(true);
        }
        setContentView(frame);
        frame.requestApplyInsets();
        WebSettings s = page.getSettings();
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true);
        s.setDomStorageEnabled(true);
        s.setJavaScriptEnabled(true);
        page.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) {
                String url = r.getUrl().toString();
                String intro = null;
                if (url.equals(ORIGIN + "share/gold")) intro = "I earned Golden Shellback.";
                if (url.equals(ORIGIN + "share/crossed")) intro = "I crossed the Line and became a Shellback.";
                if (url.equals(ORIGIN + "share/ready")) intro = "My first demo payout is ready.";
                if (url.equals(ORIGIN + "share/start")) intro = "I started mining in the TRIDENT demo.";
                if (r.isForMainFrame() && r.hasGesture() && intro != null) {
                    boolean crossed = url.endsWith("/crossed") || url.endsWith("/gold");
                    String message = intro + " Can you earn your first compass? Try the free Neptune Cash demo. https://stephen-1981.github.io/TRIDENT/join/";
                    // Only the fixed public artwork, never a screenshot of the wallet.
                    w.evaluateJavascript("document.getElementById('mineCard')?.toDataURL('image/png')",
                        data -> shareCard(message, crossed, data));
                }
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

    private void shareCard(String message, boolean crossed, String data) {
        if (isDestroyed() || isFinishing()) return;
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, message);
        String prefix = "\"data:image/png;base64,";
        if (data != null && data.startsWith(prefix) && data.length() < 6000000) {
            String name = crossed ? "crossing.png" : "voyage.png";
            try {
                byte[] png = android.util.Base64.decode(data.substring(prefix.length(), data.length()-1), android.util.Base64.DEFAULT);
                File card = new File(getCacheDir(), name);
                try (FileOutputStream out = new FileOutputStream(card)) { out.write(png); }
                android.net.Uri uri = android.net.Uri.parse("content://" + getPackageName() + ".cards/" + name);
                send.setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                send.setClipData(android.content.ClipData.newUri(getContentResolver(), "TRIDENT", uri));
            } catch (IOException | IllegalArgumentException ignored) {
                android.widget.Toast.makeText(this, "Sharing message and link only", android.widget.Toast.LENGTH_SHORT).show();
            }
        }
        startActivity(Intent.createChooser(send, "Share my voyage"));
    }

    @Override public void onBackPressed() {
        page.evaluateJavascript("(() => {const d=document.querySelector('#deal[open]')||document.querySelector('#cardPreview[open]')||document.querySelector('dialog[open]');"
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
