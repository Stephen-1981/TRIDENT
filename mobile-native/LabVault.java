package org.lionshare.trident.walletlab;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Disposable regtest-only vault. Never import user keys or receive real funds. */
final class LabVault {
    static final String FILE = "regtest-wallet-v1.enc";
    static final String ALIAS = "trident.lab.regtest.v1";
    private static final byte[] AAD = {'T','R','L',1};
    private static final int NONCE = 12, PAYLOAD = 40, TAG = 16;
    private static final int RECORD = AAD.length + NONCE + PAYLOAD + TAG;
    private static final long MODULUS = 0xffffffff00000001L;

    private LabVault() {}
    private static void require(boolean ok) throws Exception {
        if (!ok) throw new Exception("Protected storage validation failed");
    }

    private static SecretKey lookup(KeyStore ks) throws Exception {
        java.security.Key key = ks.getKey(ALIAS, null);
        require(key instanceof SecretKey && key.getEncoded() == null);
        return (SecretKey)key;
    }

    private static SecretKey createKey() throws Exception {
        KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build());
        return gen.generateKey();
    }

    private static void derive(ByteBuffer raw) throws Exception {
        long a=raw.getLong(0), b=raw.getLong(8), c=raw.getLong(16);
        long first=WalletLab.nativeFingerprint(a,b,c,0);
        long second=WalletLab.nativeFingerprint(a,b,c,1);
        require(first != 0 && second != 0);
        raw.putLong(24,first).putLong(32,second);
    }

    private static byte[] newPayload() throws Exception {
        byte[] bytes = new byte[PAYLOAD];
        try {
            ByteBuffer raw=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            SecureRandom rng=new SecureRandom();
            do {
                for (int i=0; i<24; i+=8) {
                    long n;
                    do { n=rng.nextLong(); } while (Long.compareUnsigned(n,MODULUS)>=0);
                    raw.putLong(i,n);
                }
            } while (raw.getLong(0)==0 && raw.getLong(8)==0 && raw.getLong(16)==0);
            derive(raw);
            return bytes;
        } catch (Exception e) {
            Arrays.fill(bytes,(byte)0);
            throw e;
        }
    }

    private static byte[] encrypt(SecretKey key, byte[] plain) throws Exception {
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,key);
        cipher.updateAAD(AAD);
        byte[] nonce=cipher.getIV(), encrypted=cipher.doFinal(plain);
        require(nonce.length==NONCE && encrypted.length==PAYLOAD+TAG);
        return ByteBuffer.allocate(RECORD).put(AAD).put(nonce).put(encrypted).array();
    }

    private static Opened validate(Context context, boolean created, SecretKey key, byte[] record, String reviewedRecipient, String reviewedTip) throws Exception {
        require(record.length==RECORD &&
            Arrays.equals(AAD,Arrays.copyOfRange(record,0,AAD.length)));
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key,
            new GCMParameterSpec(128,record,AAD.length,NONCE));
        cipher.updateAAD(AAD);
        byte[] plain=cipher.doFinal(record,AAD.length+NONCE,PAYLOAD+TAG);
        try {
            require(plain.length==PAYLOAD);
            ByteBuffer raw=ByteBuffer.wrap(plain).order(ByteOrder.LITTLE_ENDIAN);
            long first=raw.getLong(24), second=raw.getLong(32);
            derive(raw);
            require(first == raw.getLong(24) && second == raw.getLong(32));
            byte[] seed=Arrays.copyOf(plain,24);
            try {
                String address=WalletLab.nativeReceiveAddress(seed);
                require(address!=null && address.startsWith("nolgar1") && address.length()>16);
                String receipt="",recipient="",tip="";
                File pending=new File(context.getNoBackupFilesDir(),"ci-public-send.json");
                // Private, CI-only fixture; no import UI, external URI or network API.
                File dir=context.getNoBackupFilesDir();
                File blocks=new File(dir,"ci-receipt-blocks.json"), checkpoint=new File(dir,"ci-receipt-checkpoint.json");
                if(blocks.isFile()&&checkpoint.isFile()&&blocks.length()<=16*1024*1024&&checkpoint.length()<=64*1024){
                    try {
                        receipt=WalletLab.nativeScanReceipt(seed,java.nio.file.Files.readAllBytes(blocks.toPath()),
                            java.nio.file.Files.readAllBytes(checkpoint.toPath()));
                        if(receipt==null || !receipt.matches("[23]\\|[0-9]+\\.[0-9]{8}\\|[0-9]+"))receipt="";
                    }catch(Exception | LinkageError ignored){receipt="";}
                }
                // A zero balance alone is not proof of this specific send. Require
                // both prepared transaction input and output to appear in block 3.
                if(pending.exists()&&"3|0.00000000|0".equals(receipt)){
                    try{
                        if(pending.length()>16*1024*1024||!WalletLab.nativeVerifyTestSendInclusion(
                            java.nio.file.Files.readAllBytes(blocks.toPath()),java.nio.file.Files.readAllBytes(checkpoint.toPath()),
                            java.nio.file.Files.readAllBytes(pending.toPath())))receipt="";
                    }catch(Exception|LinkageError ignored){receipt="";}
                }
                // A send plan is available only for the explicit private CI fixture.
                // The actual native preparation repeats all checks after consent.
                if("2|0.10000000|1".equals(receipt) && !pending.exists()){
                    try {
                        org.json.JSONObject cp=new org.json.JSONObject(new String(java.nio.file.Files.readAllBytes(checkpoint.toPath()),java.nio.charset.StandardCharsets.UTF_8));
                        String proposed=cp.optString("recipient"),hash=cp.optString("tip");
                        if(proposed.startsWith("nolgar1")&&proposed.length()<=4096&&!proposed.equals(address)&&hash.matches("[0-9a-f]{80}")){
                            recipient=proposed;tip=hash;
                        }
                    }catch(Exception ignored){}
                }
                if(reviewedRecipient!=null){
                    require(!recipient.isEmpty()&&recipient.equals(reviewedRecipient)&&tip.equals(reviewedTip)&&!pending.exists());
                    String tx=WalletLab.nativeBuildTestSend(seed,java.nio.file.Files.readAllBytes(blocks.toPath()),
                        java.nio.file.Files.readAllBytes(checkpoint.toPath()),recipient.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        tip.getBytes(java.nio.charset.StandardCharsets.UTF_8),true);
                    require(tx!=null&&!tx.isEmpty()&&tx.length()<=16*1024*1024);
                    // CREATE_NEW prevents preparing a second public transaction; a partial
                    // record also locks retry. Only the CI harness may transmit this file.
                    java.nio.file.Files.write(pending.toPath(),tx.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        java.nio.file.StandardOpenOption.CREATE_NEW,java.nio.file.StandardOpenOption.WRITE,java.nio.file.StandardOpenOption.SYNC);
                    recipient="";tip="";
                }
                return new Opened(created,address,receipt,recipient,tip,pending.exists());
            } finally { Arrays.fill(seed,(byte)0); }
        } finally { Arrays.fill(plain,(byte)0); }
    }

    /** Only a public regtest address crosses into the native Activity UI. */
    static final class Opened {
        final boolean created,pending; final String address,receipt,recipient,tip;
        Opened(boolean created,String address,String receipt,String recipient,String tip,boolean pending){this.created=created;this.address=address;this.receipt=receipt;this.recipient=recipient;this.tip=tip;this.pending=pending;}
    }
    static synchronized Opened check(Context context) throws Exception {
        File base=new File(context.getNoBackupFilesDir(),FILE);
        AtomicFile file=new AtomicFile(base);
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        boolean hasFile=base.exists() || new File(base.getPath()+".bak").exists();
        boolean hasKey=ks.containsAlias(ALIAS);
        // No automatic overwrite, regeneration, or recovery of partial state.
        require(hasFile==hasKey);
        if (hasFile) {
            require(base.length() <= RECORD);
            return validate(context,false,lookup(ks),file.readFully(),null,null);
        }
        require(!new File(base.getPath()+".new").exists());
        SecretKey key=createKey();
        byte[] plain=newPayload();
        byte[] record;
        try { record=encrypt(key,plain); }
        finally { Arrays.fill(plain,(byte)0); }
        FileOutputStream stream=file.startWrite();
        try { stream.write(record);file.finishWrite(stream); }
        catch (Exception error) { file.failWrite(stream);throw error; }
        // Read and decrypt the real committed record before reporting success.
        return validate(context,true,lookup(ks),file.readFully(),null,null);
    }
    static synchronized void prepareTestSend(Context context,String recipient,String tip) throws Exception {
        File base=new File(context.getNoBackupFilesDir(),FILE);
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        require(base.isFile()&&base.length()==RECORD&&ks.containsAlias(ALIAS));
        Opened opened=validate(context,false,lookup(ks),new AtomicFile(base).readFully(),recipient,tip);
        require(opened.pending);
    }
}
