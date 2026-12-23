    // CI-only fresh alternate package restores only source fixture bound entropy.
    static synchronized boolean restorationAvailable(Context c)throws Exception {
        if(!"org.lionshare.trident.walletrestoretarget".equals(c.getPackageName()))return false;
        File d=c.getNoBackupFilesDir(),f=new File(d,FILE);
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        return !f.exists()&&!new File(f.getPath()+".bak").exists()&&!new File(f.getPath()+".new").exists()&&!ks.containsAlias(ALIAS)
            &&!EnrollmentStore.locked(c)&&!new File(d,SyncStore.RECORD).exists()&&!new File(d,SyncStore.PLAN).exists()&&!new File(d,SyncStore.ATTEMPT).exists()&&!new File(d,"ci-public-send.json").exists();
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
        byte[] seed=new byte[24],plain=new byte[PAYLOAD];
        try{
            require(consent&&restorationAvailable(c));
            byte[] pub=restoreRead(c,"ci-restore-address.txt",4096);
            require(WalletLab.nativeRestoreFixtureSeed(entered,pub,seed));
            String address=restoreSnapshots(c,seed);
            require(restorationAvailable(c));
            ByteBuffer raw=ByteBuffer.wrap(plain).order(ByteOrder.LITTLE_ENDIAN);raw.put(seed);derive(raw);
            SecretKey key=createKey();byte[] encrypted=encrypt(key,plain);
            AtomicFile f=new AtomicFile(new File(c.getNoBackupFilesDir(),FILE));
            FileOutputStream stream=f.startWrite();
            try{stream.write(encrypted);f.finishWrite(stream);}catch(Exception e){f.failWrite(stream);throw e;}
            require(address.equals(verifyRestoreFixture(c)));
        }finally{Arrays.fill(seed,(byte)0);Arrays.fill(plain,(byte)0);Arrays.fill(entered,(byte)0);}
    }
