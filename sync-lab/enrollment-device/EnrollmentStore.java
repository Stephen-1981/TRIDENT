package org.lionshare.trident.walletlab;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** One-time, immutable private regtest pairing enrollment. Never reads a
 * plaintext legacy pairing, creates replacement keys, or recovers partial
 * writes. The independently confirmed envelope is encrypted in no_backup. */
final class EnrollmentStore {
    static final String FILE="regtest-pairing-v1.enc";
    static final String ALIAS="trident.lab.regtest.pairing.v1";
    private static final byte[] HEADER={'T','R','P',1};
    private static final int NONCE=12,TAG=16,MIN_PAYLOAD=8+4+1;
    private static final int MIN_RECORD=HEADER.length+NONCE+MIN_PAYLOAD+TAG;
    private static final int MAX_RECORD=HEADER.length+NONCE+12+PairingEnvelope.MAX+TAG;

    private EnrollmentStore(){}
    private static void need(boolean ok)throws IOException {
        if(!ok)throw new IOException("Private test pairing unavailable");
    }
    private static KeyStore keyStore()throws Exception {
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);return ks;
    }
    private static boolean artifact(File dir,String name){
        return new File(dir,name).exists()||new File(dir,name+".new").exists()||
            new File(dir,name+".bak").exists();
    }
    private static boolean partial(File dir,String name){
        return new File(dir,name+".new").exists()||new File(dir,name+".bak").exists();
    }
    private static boolean obsolete(File dir){return artifact(dir,"ci-sync-pair.json");}
    private static boolean dependent(File dir){
        return artifact(dir,"ci-sync-record.json")||artifact(dir,"ci-public-send.json")||
            artifact(dir,"ci-submit-attempt.sha256")||artifact(dir,"ci-pending-plan.json");
    }
    private static boolean noPrior(File dir,KeyStore ks)throws Exception {
        return !artifact(dir,FILE)&&!ks.containsAlias(ALIAS)&&!obsolete(dir)&&!dependent(dir);
    }
    /** UI gate only: errors conservatively lock enrollment. Confirmation
     * repeats the same guard while holding this class's lock. */
    static synchronized boolean locked(Context context){
        try{return !noPrior(context.getNoBackupFilesDir(),keyStore());}
        catch(Exception|LinkageError ignored){return true;}
    }

    private static SecretKey loadKey(KeyStore ks)throws Exception{
        java.security.Key key=ks.getKey(ALIAS,null);
        need(key instanceof SecretKey&&key.getEncoded()==null);
        return (SecretKey)key;
    }
    private static SecretKey createKey()throws Exception{
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build());
        return gen.generateKey();
    }
    private static void nativeRecipient(PairingEnvelope pair)throws Exception{
        byte[] address=pair.recipient.getBytes(StandardCharsets.US_ASCII);
        try{need(WalletLab.nativeValidateTestRecipient(address));}
        finally{Arrays.fill(address,(byte)0);}
    }

    /** The explicit UI must pass a SHA-256 fingerprint obtained independently
     * of the imported bytes. This method clones the caller's array before
     * verification and wipes its own copy. Caller still owns the original. */
    static synchronized void confirm(Context context,byte[] raw,String independentFingerprint)throws Exception {
        File dir=context.getNoBackupFilesDir();KeyStore ks=keyStore();
        need(noPrior(dir,ks));
        need(raw!=null&&raw.length>0&&raw.length<=PairingEnvelope.MAX);
        byte[] copy=raw.clone(),plain=null,ciphertext=null,encoded=null;
        PairingEnvelope pair=null;
        try{
            long enrolledAt=System.currentTimeMillis();
            pair=PairingEnvelope.confirm(copy,independentFingerprint,enrolledAt);
            nativeRecipient(pair);
            need(noPrior(dir,ks));
            long now=System.currentTimeMillis();
            need(now>=enrolledAt&&now<pair.expiresMs);
            plain=ByteBuffer.allocate(12+copy.length).putLong(enrolledAt).putInt(copy.length).put(copy).array();
            SecretKey key=createKey();
            // If a later operation fails, retain the alias as a fail-closed
            // lock. Neither an interrupted write nor lost state is a re-pair.
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key);cipher.updateAAD(HEADER);
            byte[] iv=cipher.getIV();need(iv.length==NONCE);
            ciphertext=cipher.doFinal(plain);need(ciphertext.length==plain.length+TAG);
            encoded=ByteBuffer.allocate(HEADER.length+NONCE+ciphertext.length)
                .put(HEADER).put(iv).put(ciphertext).array();
            need(encoded.length>=MIN_RECORD&&encoded.length<=MAX_RECORD);
            need(!artifact(dir,FILE)&&!obsolete(dir)&&!dependent(dir));
            AtomicFile atom=new AtomicFile(new File(dir,FILE));
            FileOutputStream out=null;
            try{
                out=atom.startWrite();out.write(encoded);out.getFD().sync();
                atom.finishWrite(out);out=null;
            }finally{if(out!=null)atom.failWrite(out);}
            // AtomicFile.finishWrite does not throw on every rename failure.
            // Authenticate what was actually committed; retain alias on error.
            PairingEnvelope saved=open(context);
            need(saved!=null);
            try{need(pair.fingerprint.equals(saved.fingerprint));}
            finally{saved.clearToken();}
        }finally{
            if(pair!=null)pair.clearToken();
            Arrays.fill(copy,(byte)0);
            if(plain!=null)Arrays.fill(plain,(byte)0);
            if(ciphertext!=null)Arrays.fill(ciphertext,(byte)0);
            if(encoded!=null)Arrays.fill(encoded,(byte)0);
        }
    }

    private static byte[] boundedRecord(File file)throws IOException{
        long length=file.length();need(file.isFile()&&length>=MIN_RECORD&&length<=MAX_RECORD);
        byte[] bytes=new byte[(int)length];
        try(FileInputStream in=new FileInputStream(file)){
            int used=0;
            while(used<bytes.length){
                int n=in.read(bytes,used,bytes.length-used);need(n>0);used+=n;
            }
            need(in.read()==-1);return bytes;
        }catch(IOException|RuntimeException e){Arrays.fill(bytes,(byte)0);throw e;}
    }

    /** Return null only for a truly unpaired state. Historical enrollment
     * expiry is checked against the authenticated enrollment time; certificate
     * current-time validity remains mandatory for EVERY HTTPS connection. */
    static synchronized PairingEnvelope open(Context context)throws Exception{
        File dir=context.getNoBackupFilesDir();KeyStore ks=keyStore();
        if(noPrior(dir,ks))return null;
        need(!obsolete(dir)&&!partial(dir,FILE)&&ks.containsAlias(ALIAS));
        File file=new File(dir,FILE);need(file.isFile());
        byte[] record=null,plain=null,raw=null;PairingEnvelope pair=null;
        boolean transferred=false;
        try{
            record=boundedRecord(file);
            need(Arrays.equals(HEADER,Arrays.copyOfRange(record,0,HEADER.length)));
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,loadKey(ks),new GCMParameterSpec(128,record,HEADER.length,NONCE));
            cipher.updateAAD(HEADER);
            plain=cipher.doFinal(record,HEADER.length+NONCE,record.length-HEADER.length-NONCE);
            need(plain.length>=MIN_PAYLOAD&&plain.length<=12+PairingEnvelope.MAX);
            ByteBuffer p=ByteBuffer.wrap(plain);long enrolledAt=p.getLong();int length=p.getInt();
            need(enrolledAt>0&&enrolledAt<=System.currentTimeMillis()&&length>0&&length<=PairingEnvelope.MAX&&length==p.remaining());
            raw=new byte[length];p.get(raw);
            // GCM authenticates the exact bytes plus original confirmation time.
            pair=PairingEnvelope.confirm(raw,PairingEnvelope.fingerprint(raw),enrolledAt);
            nativeRecipient(pair);transferred=true;return pair;
        }finally{
            if(!transferred&&pair!=null)pair.clearToken();
            if(raw!=null)Arrays.fill(raw,(byte)0);
            if(plain!=null)Arrays.fill(plain,(byte)0);
            if(record!=null)Arrays.fill(record,(byte)0);
        }
    }
}
