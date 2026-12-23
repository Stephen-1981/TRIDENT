#!/usr/bin/env python3
"""Visual-only native styling overlay; run after the canonical owner-ui append.
No changes to approved shell, wallet state, crypto, networking or screenshots.
"""
from pathlib import Path
import json
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
assert "org.lionshare.trident.walletpilot" in (mobile/"build.gradle").read_text()
assert "PilotVoyage" in (mobile/"AndroidManifest.xml").read_text()
changes=json.loads(r'''{"WalletLab.java":[["NAVY=0xff03111e, GOLD=0xffe8be73, PALE=0xffe3eaf0","NAVY=PilotNativeStyle.NAVY, GOLD=PilotNativeStyle.GOLD, PALE=PilotNativeStyle.PALE"],["MUTED=0xffa2b5c6, CARD=0xff0b2234, LINE=0xff254256","MUTED=PilotNativeStyle.MUTED, CARD=PilotNativeStyle.CARD, LINE=PilotNativeStyle.LINE"],["v.setPadding(0,dp(5),0,dp(5));return v;","v.setPadding(0,dp(5),0,dp(5));PilotNativeStyle.label(v,size);return v;"],["d.setCornerRadius(dp(20));","d.setCornerRadius(dp(14));"],["brand.setTypeface(null,Typeface.BOLD);","brand.setTypeface(Typeface.create(\"serif\",Typeface.BOLD));brand.setLetterSpacing(0.12f);"],["column.addView(mode);","column.addView(mode);PilotNativeStyle.mode(mode);"],["LinearLayout portfolio=card(column);","LinearLayout portfolio=card(column);PilotNativeStyle.balanceCard(portfolio);"],["column.addView(run,runParams);","column.addView(run,runParams);PilotNativeStyle.button(run,true);"],["receive.addView(copyAddress);","receive.addView(copyAddress);PilotNativeStyle.button(copyAddress,false);"],["locked.addView(disclosure);","locked.addView(disclosure);PilotNativeStyle.check(disclosure);"],["locked.addView(sendButton);","locked.addView(sendButton);PilotNativeStyle.button(sendButton,false);"],["locked.addView(submitButton);","locked.addView(submitButton);PilotNativeStyle.button(submitButton,true);"],["header.addView(headText);","header.addView(headText,new LinearLayout.LayoutParams(0,-2,1f));"],["scroll.addView(column);setContentView(scroll);","scroll.addView(column);setContentView(scroll);\n        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);\n        // Android 15 enforces edge-to-edge for target 35. Apply absolute\n        // insets to the scroll viewport, leaving content padding unchanged.\n        // Earlier Android versions retain the normal system-fitted decor.\n        if(android.os.Build.VERSION.SDK_INT>=30){\n            getWindow().setDecorFitsSystemWindows(false);\n            scroll.setOnApplyWindowInsetsListener((v,insets)->{\n                android.graphics.Insets safe=insets.getInsets(android.view.WindowInsets.Type.systemBars()\n                    |android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());\n                v.setPadding(safe.left,safe.top,safe.right,safe.bottom);\n                return android.view.WindowInsets.CONSUMED;\n            });\n            scroll.requestApplyInsets();\n        }"]],"EnrollmentPanel.java":[["title.setTextColor(0xffe8be73);title.setTextSize(20);box.addView(title);","title.setTextColor(PilotNativeStyle.GOLD);title.setTextSize(20);PilotNativeStyle.label(title,20);box.addView(title);"],["status.setTextColor(0xffe3eaf0);","status.setTextColor(PilotNativeStyle.PALE);status.setTextSize(14);PilotNativeStyle.label(status,14);"],["preview.setTextColor(0xffe3eaf0);","preview.setTextColor(PilotNativeStyle.PALE);preview.setTextSize(14);PilotNativeStyle.label(preview,14);"],["box.addView(choose);","box.addView(choose);PilotNativeStyle.button(choose,false);"],["box.addView(fingerprint);","box.addView(fingerprint);PilotNativeStyle.field(fingerprint);"],["box.addView(confirm);","box.addView(confirm);PilotNativeStyle.button(confirm,true);"],["box.addView(cancel);","box.addView(cancel);PilotNativeStyle.button(cancel,false);"]],"RecoveryPanel.java":[["NAVY=0xff03111e,GOLD=0xffe8be73,PALE=0xffe3eaf0,MUTED=0xffa2b5c6,CARD=0xff0b2234,LINE=0xff254256","NAVY=PilotNativeStyle.NAVY,GOLD=PilotNativeStyle.GOLD,PALE=PilotNativeStyle.PALE,MUTED=PilotNativeStyle.MUTED,CARD=PilotNativeStyle.CARD,LINE=PilotNativeStyle.LINE"],["t.setPadding(0,dp(6),0,dp(6));return t;","t.setPadding(0,dp(6),0,dp(6));PilotNativeStyle.label(t,size);return t;"],["box.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;","box.addView(b,new LinearLayout.LayoutParams(-1,-2));PilotNativeStyle.button(b,primary);return b;"],["backup.addView(consent);","backup.addView(consent);PilotNativeStyle.check(consent);"],["backup.addView(entered);","backup.addView(entered);PilotNativeStyle.field(entered);"]],"WalletLabInstrumentation.java":[["            require(expected.equals(wallet.getIntent().getStringExtra(PilotVoyage.SECTION))&&wallet.getIntent().getData()==null,\"fixed native hint absent\");","            require(expected.equals(wallet.getIntent().getStringExtra(PilotVoyage.SECTION))&&wallet.getIntent().getData()==null,\"fixed native hint absent\");\n            pairStage=routeStage+\"_wallet_focus\";awaitPilotFocus(wallet);\n            final Activity protectedWallet=wallet;\n            // Sample UI state on main, assert on instrumentation thread so a\n            // failed contract yields only a bounded static failure category.\n            final boolean[] uiContract=new boolean[4];\n            runOnMainSync(()->{\n                uiContract[0]=(protectedWallet.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0;\n                View v=findText(protectedWallet.getWindow().getDecorView(),\"Open test wallet\",false);\n                uiContract[1]=v instanceof Button;\n                if(v instanceof Button){\n                    Button b=(Button)v;\n                    uiContract[2]=b.getBackground() instanceof android.graphics.drawable.StateListDrawable;\n                    uiContract[3]=b.getMinHeight()>=Math.round(48*b.getResources().getDisplayMetrics().density);\n                }\n            });\n            pairStage=routeStage+\"_secure_flag\";require(uiContract[0],\"protected wallet window not secure\");\n            pairStage=routeStage+\"_control_lookup\";require(uiContract[1],\"native open control missing\");\n            pairStage=routeStage+\"_background\";require(uiContract[2],\"native control background changed\");\n            pairStage=routeStage+\"_min_height\";require(uiContract[3],\"native control minimum height changed\");"]]}''')
generated={}
for name,pairs in changes.items():
    s=(mobile/name).read_text()
    for old,new in pairs:
        assert s.count(old)==1,(name,old[:90],s.count(old))
        s=s.replace(old,new)
    generated[name]=s
assert "final class PilotNativeStyle" not in generated["WalletLab.java"]
generated["WalletLab.java"]=generated["WalletLab.java"].rstrip()+"\n"+r'''
/** Native visual tokens from approved Voyage v0.3.7. No wallet data, actions
 * or lifecycle decisions belong here. Android system serif is used in place
 * of Georgia, and system sans in place of Segoe UI. */
final class PilotNativeStyle {
    static final int NAVY=0xff030f1b, GOLD=0xffffda95, PALE=0xfff6f5ef,
        MUTED=0xffafc6d6, CARD=0xff0a2132, LINE=0xff284256;
    static final int INK=0xff10212d, BUTTON=0xff102d41, BUTTON_LINE=0xff416079;
    private static final int DIM=0xff91aabd, DISABLED=0xff071d2f;
    private static int dp(View v,float value){return Math.round(value*v.getResources().getDisplayMetrics().density);}
    private static GradientDrawable background(View v,int color,int border,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(v,radius));
        d.setStroke(dp(v,1),border);return d;
    }
    private static GradientDrawable gold(View v,boolean pressed){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{pressed?0xffffedc4:0xffffe7ae,pressed?0xffffda95:0xfff3ba62});
        d.setCornerRadius(dp(v,9));d.setStroke(dp(v,1),0xffffe9b6);return d;
    }
    static void button(Button b,boolean primary){
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},background(b,DISABLED,LINE,9));
        states.addState(new int[]{android.R.attr.state_pressed},primary?gold(b,true):background(b,CARD,GOLD,9));
        states.addState(new int[]{android.R.attr.state_focused},primary?gold(b,true):background(b,BUTTON,GOLD,9));
        states.addState(new int[]{},primary?gold(b,false):background(b,BUTTON,BUTTON_LINE,9));
        states.setEnterFadeDuration(90);states.setExitFadeDuration(90);
        b.setBackgroundTintList(null);b.setBackground(states);
        b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},
            new int[]{DIM,primary?INK:PALE}));
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setTextSize(15);b.setSingleLine(false);b.setMaxLines(Integer.MAX_VALUE);b.setMinHeight(Math.max(b.getMinHeight(),dp(b,48)));
        b.setPadding(dp(b,14),dp(b,12),dp(b,14),dp(b,12));b.setGravity(Gravity.CENTER);
        if(b.getLayoutParams() instanceof LinearLayout.LayoutParams){
            LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)b.getLayoutParams();
            if(p.topMargin==0)p.topMargin=dp(b,7);
            b.setLayoutParams(p);
        }
    }
    static void check(CheckBox b){
        b.setButtonTintList(new ColorStateList(new int[][]{
            new int[]{-android.R.attr.state_enabled},new int[]{android.R.attr.state_checked},new int[]{}},
            new int[]{DIM,GOLD,MUTED}));
        b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{DIM,PALE}));
        b.setTextSize(14);b.setMinHeight(dp(b,48));
    }
    static void field(EditText e){
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},background(e,DISABLED,LINE,9));
        states.addState(new int[]{android.R.attr.state_focused},background(e,NAVY,GOLD,9));
        states.addState(new int[]{},background(e,NAVY,BUTTON_LINE,9));
        e.setBackgroundTintList(null);e.setBackground(states);
        e.setTextColor(PALE);e.setHintTextColor(MUTED);e.setTextSize(15);
        e.setMinHeight(dp(e,48));e.setPadding(dp(e,12),dp(e,12),dp(e,12),dp(e,12));
    }
    static void label(TextView v,int size){
        v.setLineSpacing(dp(v,2),1.08f);
        if(size>=18)v.setTypeface(Typeface.create("serif",Typeface.NORMAL));
    }
    static void balanceCard(LinearLayout box){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff0c3043,0xff06192a});
        d.setCornerRadius(dp(box,15));d.setStroke(dp(box,1),0xff315367);box.setBackground(d);
    }
    static void mode(TextView v){
        v.setTextColor(GOLD);v.setBackground(background(v,NAVY,BUTTON_LINE,9));
        v.setPadding(dp(v,12),dp(v,8),dp(v,12),dp(v,8));
        if(v.getLayoutParams() instanceof LinearLayout.LayoutParams){
            LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)v.getLayoutParams();
            p.topMargin=dp(v,12);v.setLayoutParams(p);
        }
    }
}
'''
# Protect the existing production test invariants. Styling never touches the
# underlying source-of-truth views' tags, text, listeners or privacy controls.
wallet=generated["WalletLab.java"]
assert "getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,WindowManager.LayoutParams.FLAG_SECURE);" in wallet
assert 'receiveAddress.setTag("regtest-receive-address")' in wallet
assert 'receiveAddress.setTextIsSelectable(false)' in wallet
assert 'receiptValue.setTag("ci-test-receipt")' in wallet
assert 'phrase.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO)' in generated["RecoveryPanel.java"]
assert 'entered.setSaveEnabled(false)' in generated["RecoveryPanel.java"]
assert 'fingerprint.setSaveEnabled(false)' in generated["EnrollmentPanel.java"]
for name,s in generated.items():(mobile/name).write_text(s)
print("TRIDENT_APPROVED_NATIVE_VISUAL_TOKENS_APPENDED")
