    // Disposable regtest only. The user supplies a separately retained public address.
    // The alternate test package additionally has to match both historical snapshots.
    private static boolean fixtureTarget(Context c){
        return "org.lionshare.trident.walletrestoretarget".equals(c.getPackageName());
    }
    static synchronized boolean restorationAvailable(Context c)throws Exception{
        if(!fixtureTarget(c)&&!"org.lionshare.trident.walletpilot".equals(c.getPackageName()))return false;
        File dir=c.getNoBackupFilesDir();
        for(String name:new String[]{FILE,BACKUP_MARKER,SyncStore.RECORD,SyncStore.PLAN,
                SyncStore.ATTEMPT,"ci-public-send.json",EnrollmentStore.FILE}){
            for(String suffix:new String[]{"",".new",".bak"}){
                if(new File(dir,name+suffix).exists())return false;
            }
        }
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        return !ks.containsAlias(ALIAS)&&!EnrollmentStore.locked(c);
    }
    static synchronized void restorePaper(Context c,byte[] entered,String address,boolean consent)throws Exception{
        byte[] seed=new byte[24],plain=new byte[PAYLOAD];
        try{
            require(consent&&restorationAvailable(c));
            require(address!=null&&address.length()==3482&&address.startsWith("nolgar1"));
            byte[] pub=address.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            require(WalletLab.nativeValidateTestRecipient(pub));
            require(WalletLab.nativeRestoreFixtureSeed(entered,pub,seed));
            require(address.equals(WalletLab.nativeReceiveAddress(seed)));
            if(fixtureTarget(c))require(address.equals(restoreSnapshots(c,seed)));
            ByteBuffer raw=ByteBuffer.wrap(plain).order(ByteOrder.LITTLE_ENDIAN);raw.put(seed);derive(raw);
            require(restorationAvailable(c));
            SecretKey key=createKey();
            byte[] encrypted=encrypt(key,plain);
            AtomicFile f=new AtomicFile(new File(c.getNoBackupFilesDir(),FILE));
            FileOutputStream stream=f.startWrite();
            try{stream.write(encrypted);f.finishWrite(stream);}catch(Exception e){f.failWrite(stream);throw e;}
            byte[] reopened=verifiedSeed(c);
            try{
                require(java.security.MessageDigest.isEqual(seed,reopened));
                require(address.equals(WalletLab.nativeReceiveAddress(reopened)));
            }finally{Arrays.fill(reopened,(byte)0);}
        }finally{Arrays.fill(seed,(byte)0);Arrays.fill(plain,(byte)0);Arrays.fill(entered,(byte)0);}
    }
    private static byte[] restoreRead(Context c,String name,long limit)throws Exception{
        require(name.startsWith("ci-restore-"));
        File f=new File(c.getNoBackupFilesDir(),name);
        require(f.isFile()&&f.length()>0&&f.length()<=limit);
        byte[] v=java.nio.file.Files.readAllBytes(f.toPath());require(v.length>0&&v.length<=limit);return v;
    }
    private static String restoreSnapshots(Context c,byte[] seed)throws Exception{
        require("org.lionshare.trident.walletrestoretarget".equals(c.getPackageName()));
        byte[] pub=restoreRead(c,"ci-restore-address.txt",4096);
        String address=new String(pub,java.nio.charset.StandardCharsets.US_ASCII);
        require(address.startsWith("nolgar1")&&address.equals(WalletLab.nativeReceiveAddress(seed)));
        byte[] b2=restoreRead(c,"ci-restore-blocks-2.json",16*1024*1024),p2=restoreRead(c,"ci-restore-checkpoint-2.json",64*1024);
        byte[] b3=restoreRead(c,"ci-restore-blocks-3.json",16*1024*1024),p3=restoreRead(c,"ci-restore-checkpoint-3.json",64*1024);
        byte[] tx=restoreRead(c,"ci-restore-transaction.json",16*1024*1024);
        org.json.JSONObject a=new org.json.JSONObject(new String(p2,java.nio.charset.StandardCharsets.UTF_8)),b=new org.json.JSONObject(new String(p3,java.nio.charset.StandardCharsets.UTF_8));
        require(a.getString("first").equals(b.getString("first"))&&a.getString("address").equals(address)&&b.getString("address").equals(address)&&a.getInt("height")==2&&b.getInt("height")==3);
        require("2|0.10000000|1".equals(WalletLab.nativeScanReceipt(seed,b2,p2)));
        require("3|0.00000000|0".equals(WalletLab.nativeScanReceipt(seed,b3,p3)));
        require(WalletLab.nativeVerifyTestSendInclusion(b3,p3,tx));
        return address;
    }
    static synchronized String verifyRestoreFixture(Context c)throws Exception {
        require("org.lionshare.trident.walletrestoretarget".equals(c.getPackageName())&&!EnrollmentStore.locked(c));
        byte[] seed=verifiedSeed(c);try{return restoreSnapshots(c,seed);}finally{Arrays.fill(seed,(byte)0);}
    }
    static synchronized void restoreFixture(Context c,byte[] entered,boolean consent)throws Exception{
        try{
            require(fixtureTarget(c));
            String expected=new String(restoreRead(c,"ci-restore-address.txt",4096),java.nio.charset.StandardCharsets.US_ASCII);
            restorePaper(c,entered,expected,consent);
        }finally{Arrays.fill(entered,(byte)0);}
    }
