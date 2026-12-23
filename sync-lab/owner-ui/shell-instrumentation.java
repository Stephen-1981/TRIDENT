    private android.view.accessibility.AccessibilityNodeInfo pilotFind(android.view.accessibility.AccessibilityNodeInfo n,String label,boolean prefix,int depth){
        if(n==null||depth>32)return null;
        String actual=n.getText()==null?String.valueOf(n.getContentDescription()):String.valueOf(n.getText());
        if(n.isVisibleToUser()&&n.isEnabled()&&(prefix?actual.startsWith(label):actual.equals(label)))return n;
        for(int i=0;i<n.getChildCount();i++){android.view.accessibility.AccessibilityNodeInfo f=pilotFind(n.getChild(i),label,prefix,depth+1);if(f!=null)return f;}
        return null;
    }
    private android.webkit.WebView pilotWeb(View v){
        if(v instanceof android.webkit.WebView)return (android.webkit.WebView)v;
        if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++){android.webkit.WebView w=pilotWeb(g.getChildAt(i));if(w!=null)return w;}}
        return null;
    }
    private void pilotTap(String label,boolean prefix)throws Exception{
        android.app.UiAutomation ui=getUiAutomation();
        android.view.accessibility.AccessibilityNodeInfo n=null;
        for(int i=0;i<100;i++){
            android.view.accessibility.AccessibilityNodeInfo root=ui.getRootInActiveWindow();
            if(root!=null&&getTargetContext().getPackageName().contentEquals(root.getPackageName()))n=pilotFind(root,label,prefix,0);
            if(n!=null)break;SystemClock.sleep(100);
        }
        require(n!=null,"approved visible control not found");
        android.graphics.Rect r=new android.graphics.Rect();n.getBoundsInScreen(r);
        require(r.width()>0&&r.height()>0,"invalid pilot control bounds");
        long t=SystemClock.uptimeMillis();
        android.view.MotionEvent down=android.view.MotionEvent.obtain(t,t,android.view.MotionEvent.ACTION_DOWN,r.centerX(),r.centerY(),0);
        try{
            down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);require(ui.injectInputEvent(down,true),"pilot tap down failed");
            SystemClock.sleep(80);
            android.view.MotionEvent up=android.view.MotionEvent.obtain(t,SystemClock.uptimeMillis(),android.view.MotionEvent.ACTION_UP,r.centerX(),r.centerY(),0);
            try{up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);require(ui.injectInputEvent(up,true),"pilot tap up failed");}finally{up.recycle();}
        }finally{down.recycle();}
    }
    private void pilotCapture(String file,String label,boolean prefix,File dir)throws Exception{
        require(file.equals("ci-ui-home.png")||file.equals("ci-ui-pay.png"),"unknown demo capture");
        require(!new File(dir,LabVault.FILE).exists()&&!new File(dir,EnrollmentStore.FILE).exists(),"demo capture after wallet creation");
        android.app.UiAutomation ui=getUiAutomation();
        boolean visible=false;
        for(int i=0;i<50;i++){
            android.view.accessibility.AccessibilityNodeInfo root=ui.getRootInActiveWindow();
            if(root!=null&&getTargetContext().getPackageName().contentEquals(root.getPackageName())&&pilotFind(root,label,prefix,0)!=null){visible=true;break;}
            SystemClock.sleep(100);
        }
        require(visible,"demo is not approved app shell");
        android.graphics.Bitmap picture=ui.takeScreenshot();
        require(picture!=null,"shell screenshot unavailable");
        try(java.io.FileOutputStream out=new java.io.FileOutputStream(new File(dir,file))){
            require(picture.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out),"shell screenshot write failed");
        }finally{picture.recycle();}
    }
    private void pilotNativeTap(String label,boolean prefix,String expected,Activity shell,File dir)throws Exception{
        ActivityMonitor monitor=addMonitor("org.lionshare.trident.walletlab.WalletLab",null,false);
        Activity wallet=null;
        final String routeStage=pairStage;
        try{
            pairStage=routeStage+"_shell_focus";awaitPilotFocus(shell);
            pairStage=routeStage+"_touch";pilotTap(label,prefix);
            pairStage=routeStage+"_monitor";wallet=waitForMonitorWithTimeout(monitor,10000);
            require(wallet!=null,"protected native wallet did not open");
            pairStage=routeStage+"_fixed_hint";
            require(expected.equals(wallet.getIntent().getStringExtra(PilotVoyage.SECTION))&&wallet.getIntent().getData()==null,"fixed native hint absent");
            pairStage=routeStage+"_no_state";
            require(!new File(dir,LabVault.FILE).exists()&&!new File(dir,EnrollmentStore.FILE).exists(),"navigation unexpectedly created state");
        }finally{
            removeMonitor(monitor);
            final Activity w=wallet;if(w!=null)runOnMainSync(w::finish);
            waitForIdleSync();
        }
        pairStage=routeStage+"_return_focus";awaitPilotFocus(shell);
    }
    private String pilotDeviceCategory(){
        android.content.Context context=getTargetContext();
        android.os.PowerManager power=(android.os.PowerManager)context.getSystemService(android.content.Context.POWER_SERVICE);
        android.app.KeyguardManager keyguard=(android.app.KeyguardManager)context.getSystemService(android.content.Context.KEYGUARD_SERVICE);
        if(power==null||keyguard==null)return "device_services_unavailable";
        if(!power.isInteractive())return "screen_not_interactive";
        if(keyguard.isKeyguardLocked()||keyguard.isDeviceLocked())return "keyguard_locked";
        return "interactive_unlocked";
    }
    private String pilotFocusCategory(Activity activity){
        String device=pilotDeviceCategory();
        if(!"interactive_unlocked".equals(device))return device;
        final String[] activityState={"activity_state_unavailable"};
        runOnMainSync(()->{
            View decor=activity.getWindow().peekDecorView();
            if(activity.isFinishing()||activity.isDestroyed())activityState[0]="activity_stopped";
            else if(decor==null||!decor.isAttachedToWindow())activityState[0]="decor_not_attached";
            else if(decor.getWindowVisibility()!=View.VISIBLE||!decor.isShown())activityState[0]="decor_not_visible";
            else if(activity.hasWindowFocus())activityState[0]="focus_changed_during_observation";
            else activityState[0]="decor_visible_unfocused";
        });
        android.view.accessibility.AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();
        if(root==null)return activityState[0]+"_root_unavailable";
        CharSequence pkg=root.getPackageName();
        String category="other_window";
        if(pkg==null)category="root_package_unavailable";
        else if(getTargetContext().getPackageName().contentEquals(pkg))category="pilot_window";
        else if("com.android.systemui".contentEquals(pkg))category="system_ui_window";
        else if("com.android.permissioncontroller".contentEquals(pkg)||"com.google.android.permissioncontroller".contentEquals(pkg))category="permission_window";
        else if("com.google.android.setupwizard".contentEquals(pkg)||"com.android.provision".contentEquals(pkg))category="setup_window";
        else if("com.google.android.apps.nexuslauncher".contentEquals(pkg)||"com.android.launcher3".contentEquals(pkg))category="launcher_window";
        return activityState[0]+"_"+category;
    }
    private void awaitPilotFocus(Activity activity){
        // Keep the original actual-window-focus criterion and eight-second bound.
        try{awaitFocus(activity);}
        catch(AssertionError failure){
            try{pairStage=pairStage+"_"+pilotFocusCategory(activity);}
            catch(RuntimeException ignored){pairStage=pairStage+"_focus_category_unavailable";}
            throw failure;
        }
    }
    private void verifyPilotShell()throws Exception{
        pairStage="pilot_static_routes";
        final String base="https://trident.invalid/";
        for(String n:new String[]{"wallet","receive","send","pair","recovery"}){
            require(n.equals(PilotVoyage.nativeSection(base+"native/"+n,true,true)),"native route missing");
            require(PilotVoyage.nativeSection(base+"native/"+n,false,true)==null,"subframe route accepted");
            require(PilotVoyage.nativeSection(base+"native/"+n,true,false)==null,"non-gesture route accepted");
        }
        require("home".equals(PilotVoyage.shellPage(base+"shell/home",true,true)),"shell reset route missing");
        for(String bad:new String[]{base+"native/send?amount=9",base+"native/send#payload","https://example.invalid/native/send",base+"native/%73end","https://trident.invalid.evil/native/send","file:///native/send",base+"native/unknown",base+"share/gold"}){
            require(PilotVoyage.nativeSection(bad,true,true)==null&&PilotVoyage.shellPage(bad,true,true)==null,"unexpected route accepted");
        }
        File dir=getTargetContext().getNoBackupFilesDir();
        require(!new File(dir,LabVault.FILE).exists()&&!new File(dir,EnrollmentStore.FILE).exists(),"unexpected initial wallet");
        // Initialise the real accessibility input channel before launch.
        getUiAutomation();
        pairStage="pilot_device_preflight";
        String device=pilotDeviceCategory();
        if(!"interactive_unlocked".equals(device)){pairStage=pairStage+"_"+device;throw new AssertionError("emulator must be awake and unlocked");}
        pairStage="pilot_shell_launch";
        Activity shell=startActivitySync(new Intent(Intent.ACTION_MAIN).setClassName(getTargetContext().getPackageName(),
            "org.lionshare.trident.walletlab.PilotVoyage").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try{
            AtomicReference<Boolean> ready=new AtomicReference<>(false);
            for(int i=0;i<100;i++){
                runOnMainSync(()->{
                    android.webkit.WebView w=pilotWeb(shell.getWindow().getDecorView());
                    if(w!=null&&w.getProgress()==100){
                        android.webkit.WebSettings settings=w.getSettings();
                        require(settings.getJavaScriptEnabled()&&!settings.getDomStorageEnabled()&&settings.getBlockNetworkLoads()&&!settings.getAllowFileAccess()&&!settings.getAllowContentAccess(),"shell security settings changed");
                        ready.set(true);
                    }
                });
                if(ready.get())break;
                SystemClock.sleep(100);
            }
            require(ready.get(),"shell did not load");
            pairStage="pilot_home_capture_focus";awaitPilotFocus(shell);pairStage="pilot_home_capture";pilotCapture("ci-ui-home.png","Start your voyage",true,dir);pairStage="pilot_home_real_tap";pilotNativeTap("Start your voyage",true,"wallet",shell,dir);
            pairStage="pilot_pay_tab";pilotTap("Pay",false);pairStage="pilot_pay_capture_focus";awaitPilotFocus(shell);pairStage="pilot_pay_capture";pilotCapture("ci-ui-pay.png","Open native receive",false,dir);pairStage="pilot_pay_real_tap";pilotNativeTap("Open native receive",false,"receive",shell,dir);
            pairStage="pilot_send_tab";pilotTap("Send",false);pairStage="pilot_send_real_tap";pilotNativeTap("Open native send",false,"send",shell,dir);
            pairStage="pilot_profile_tab";pilotTap("Profile",false);pairStage="pilot_profile_real_tap";pilotNativeTap("My wallet",false,"wallet",shell,dir);
        }finally{
            runOnMainSync(shell::finish);waitForIdleSync();
        }
    }
