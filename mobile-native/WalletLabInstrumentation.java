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

/** Separate test APK only. Drives the real Activity without altering its secure window. */
public final class WalletLabInstrumentation extends Instrumentation {
    @Override public void onCreate(Bundle arguments) {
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
                View control = findText(root,"Run native check",false);
                if (ready==null || !(control instanceof Button) || !control.isEnabled() || !control.isShown()) {
                    phase.set("visible enabled test controls missing"); return;
                }
                phase.set(control.performClick() ? "clicked" : "click failed");
            });
            require("clicked".equals(phase.get()), phase.get());
            AtomicReference<String> status = new AtomicReference<>("waiting for result");
            for (int i=0; i<120; i++) {
                runOnMainSync(() -> {
                    View root = lab.getWindow().getDecorView();
                    View pass = findText(root,"PASS · native address and recovery checks",true);
                    View fail = findText(root,"FAIL",true);
                    if (pass instanceof TextView) status.set(((TextView)pass).getText().toString());
                    else if (fail instanceof TextView) status.set(((TextView)fail).getText().toString());
                });
                if (status.get().startsWith("PASS") || status.get().startsWith("FAIL")) break;
                SystemClock.sleep(250);
            }
            require(status.get().startsWith("PASS · native address and recovery checks ("),status.get());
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
