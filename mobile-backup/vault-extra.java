
    static final String BACKUP_MARKER="regtest-backup-rehearsal-v1";
    private static byte[] verifiedSeed(Context context)throws Exception{
        File base=new File(context.getNoBackupFilesDir(),FILE);
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        require(base.isFile()&&base.length()==RECORD&&ks.containsAlias(ALIAS));
        byte[] record=new AtomicFile(base).readFully();
        require(record.length==RECORD&&Arrays.equals(AAD,Arrays.copyOfRange(record,0,AAD.length)));
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,lookup(ks),new GCMParameterSpec(128,record,AAD.length,NONCE));
        cipher.updateAAD(AAD);
        byte[] plain=cipher.doFinal(record,AAD.length+NONCE,PAYLOAD+TAG);
        try {
            require(plain.length==PAYLOAD);
            ByteBuffer raw=ByteBuffer.wrap(plain).order(ByteOrder.LITTLE_ENDIAN);
            long first=raw.getLong(24),second=raw.getLong(32);derive(raw);
            require(first==raw.getLong(24)&&second==raw.getLong(32));
            return Arrays.copyOf(plain,24);
        }finally{Arrays.fill(plain,(byte)0);}
    }
    static synchronized String backupPhrase(Context context)throws Exception{
        byte[] seed=verifiedSeed(context);
        try {
            String phrase=WalletLab.nativeBackupPhrase(seed);
            require(phrase!=null&&phrase.matches("[a-z]+( [a-z]+){17}")&&phrase.length()<=256);
            return phrase;
        }finally{Arrays.fill(seed,(byte)0);}
    }
    static synchronized boolean verifyBackup(Context context,byte[] entered)throws Exception{
        byte[] seed=verifiedSeed(context);
        try {
            if(!WalletLab.nativeVerifyBackupPhrase(seed,entered))return false;
            AtomicFile marker=new AtomicFile(new File(context.getNoBackupFilesDir(),BACKUP_MARKER));
            byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(
                new AtomicFile(new File(context.getNoBackupFilesDir(),FILE)).readFully());
            FileOutputStream out=marker.startWrite();
            try{out.write(digest);marker.finishWrite(out);}
            catch(Exception e){marker.failWrite(out);throw e;}
            return java.security.MessageDigest.isEqual(digest,marker.readFully());
        }finally{Arrays.fill(seed,(byte)0);Arrays.fill(entered,(byte)0);}
    }
    static synchronized boolean backupVerified(Context context)throws Exception{
        File marker=new File(context.getNoBackupFilesDir(),BACKUP_MARKER);
        if(!marker.isFile()||marker.length()!=32)return false;
        byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(
            new AtomicFile(new File(context.getNoBackupFilesDir(),FILE)).readFully());
        return java.security.MessageDigest.isEqual(digest,new AtomicFile(marker).readFully());
    }
